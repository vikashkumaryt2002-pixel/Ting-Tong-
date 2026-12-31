package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary

const val LIVE_MIN_FOLLOWERS = 100L

private enum class LiveSourceOption {
    CAMERA,
    PHONE_SCREEN,
}

@Composable
internal fun LiveStreamOverlayPanel(
    followersCount: Long,
    onSwitchToShort: () -> Unit,
    onPickGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUnlocked = followersCount >= LIVE_MIN_FOLLOWERS
    if (!isUnlocked) {
        LockedLiveCard(
            followersCount = followersCount,
            onSwitchToShort = onSwitchToShort,
            onPickGallery = onPickGallery,
            modifier = modifier,
        )
    } else {
        UnlockedLiveCard(
            followersCount = followersCount,
            onSwitchToShort = onSwitchToShort,
            modifier = modifier,
        )
    }
}

@Composable
private fun LockedLiveCard(
    followersCount: Long,
    onSwitchToShort: () -> Unit,
    onPickGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = followersCount.coerceIn(0L, LIVE_MIN_FOLLOWERS)
    val remaining = (LIVE_MIN_FOLLOWERS - clamped).coerceAtLeast(0L)
    val progress = clamped.toFloat() / LIVE_MIN_FOLLOWERS.toFloat()

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianBackground.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, CoralRose.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_locked_card"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(CoralRose.copy(alpha = 0.18f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.live_locked_title),
                    tint = CoralRose,
                    modifier = Modifier.size(30.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.live_locked_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.live_locked_body),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Real follower progress bar toward 100 followers unlock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurfaceVariant.copy(alpha = 0.72f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$clamped / $LIVE_MIN_FOLLOWERS followers",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "$remaining more needed",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberAqua,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = CoralRose,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Preview of modes that unlock at 100 followers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LockedModeChip(
                    icon = Icons.Rounded.Videocam,
                    label = stringResource(R.string.live_camera_option),
                    modifier = Modifier.weight(1f),
                )
                LockedModeChip(
                    icon = Icons.Rounded.ScreenShare,
                    label = stringResource(R.string.live_screen_option),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = stringResource(R.string.post_pick_gallery),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Button(
                    onClick = onSwitchToShort,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralRose,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("live_record_short_button"),
                ) {
                    Text(
                        text = stringResource(R.string.live_switch_short),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedModeChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun UnlockedLiveCard(
    followersCount: Long,
    onSwitchToShort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedOption by remember { mutableStateOf(LiveSourceOption.CAMERA) }
    var screenPermissionStatus by remember { mutableStateOf<String?>(null) }
    var screenPermissionGranted by remember { mutableStateOf(false) }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            screenPermissionGranted = true
            screenPermissionStatus = context.getString(R.string.live_screen_permission_granted)
        } else {
            screenPermissionGranted = false
            screenPermissionStatus = context.getString(R.string.live_screen_permission_cancelled)
        }
    }

    val launchScreenSharePrompt: () -> Unit = {
        val projectionManager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE)
            as? MediaProjectionManager
        if (projectionManager != null) {
            screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
        } else {
            screenPermissionGranted = false
            screenPermissionStatus = context.getString(R.string.live_screen_unavailable)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ObsidianBackground.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, CyberAqua.copy(alpha = 0.50f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_unlocked_card"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CyberAqua.copy(alpha = 0.16f),
                border = BorderStroke(0.75.dp, CyberAqua.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = CyberAqua,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "$followersCount followers · Unlocked",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberAqua,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.live_choose_source_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiveSourceSelectorTile(
                    icon = Icons.Rounded.Videocam,
                    title = stringResource(R.string.live_camera_option),
                    subtitle = stringResource(R.string.live_camera_option_desc),
                    selected = selectedOption == LiveSourceOption.CAMERA,
                    accent = CoralRose,
                    onClick = {
                        selectedOption = LiveSourceOption.CAMERA
                        screenPermissionStatus = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_option_camera"),
                )
                LiveSourceSelectorTile(
                    icon = Icons.Rounded.ScreenShare,
                    title = stringResource(R.string.live_screen_option),
                    subtitle = stringResource(R.string.live_screen_option_desc),
                    selected = selectedOption == LiveSourceOption.PHONE_SCREEN,
                    accent = CyberAqua,
                    onClick = { selectedOption = LiveSourceOption.PHONE_SCREEN },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_option_screen"),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Honest status / backend setup notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (screenPermissionGranted && selectedOption == LiveSourceOption.PHONE_SCREEN) {
                    CyberAqua.copy(alpha = 0.14f)
                } else {
                    ObsidianSurfaceVariant.copy(alpha = 0.85f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (screenPermissionGranted && selectedOption == LiveSourceOption.PHONE_SCREEN) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Info
                        },
                        contentDescription = null,
                        tint = if (screenPermissionGranted && selectedOption == LiveSourceOption.PHONE_SCREEN) {
                            CyberAqua
                        } else {
                            CoralRose
                        },
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = when {
                            selectedOption == LiveSourceOption.PHONE_SCREEN && screenPermissionStatus != null -> {
                                screenPermissionStatus!!
                            }
                            selectedOption == LiveSourceOption.PHONE_SCREEN -> {
                                stringResource(R.string.live_screen_setup_body)
                            }
                            else -> {
                                stringResource(R.string.live_setup_body)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedOption == LiveSourceOption.PHONE_SCREEN) {
                Button(
                    onClick = launchScreenSharePrompt,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberAqua,
                        contentColor = ObsidianBackground,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("live_start_screen_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenShare,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.live_allow_screen_share),
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Button(
                    onClick = onSwitchToShort,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralRose,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("live_record_short_button"),
                ) {
                    Text(
                        text = stringResource(R.string.live_switch_short),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveSourceSelectorTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) accent else Color.White.copy(alpha = 0.16f),
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else Color.White,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}
