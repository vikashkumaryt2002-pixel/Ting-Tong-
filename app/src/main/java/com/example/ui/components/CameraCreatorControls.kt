package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary

enum class CreatorMode(val labelRes: Int) {
    VIDEO(R.string.mode_video),
    SHORT(R.string.mode_short),
    LIVE(R.string.mode_live),
    POST(R.string.mode_post),
}

enum class CameraFilterPreset(
    val label: String,
    val tintColor: Color,
    val swatchColors: List<Color>,
) {
    NONE("Normal", Color.Transparent, listOf(Color(0xFF3A3A3D), Color(0xFF6B6B72))),
    WARM("Warm", Color(0x30FF8A3D), listOf(Color(0xFFFF8A3D), Color(0xFFFFC15E))),
    COOL("Aqua", Color(0x2E00E5FF), listOf(Color(0xFF00B4D8), Color(0xFF48CAE4))),
    ROSE("Rose", Color(0x2EFF2D55), listOf(Color(0xFFFF2D55), Color(0xFFFF758F))),
    MONO("Noir", Color(0x55121216), listOf(Color(0xFF1F1F24), Color(0xFF8E8E93))),
}

val PresetCreatorSounds = listOf(
    "Original Sound",
    "Desi Bassline Mix · DJ Aarav",
    "Midnight Lo-Fi Beat · Pulse",
    "Monsoon Chai Vibes · Ananya",
    "Street Phonk Bounce · Kix",
    "Neon Drive Synth · Riya",
    "Bhangra Dhol Drop · Punjabi Club",
)

private val SparkleRingBrush = Brush.sweepGradient(
    listOf(CoralRose, Color(0xFFB14CFF), CyberAqua, CoralRose)
)

@Composable
internal fun CameraTopBar(
    selectedSound: String,
    isRecording: Boolean,
    activeFilter: CameraFilterPreset,
    onClose: () -> Unit,
    onOpenSoundPicker: () -> Unit,
    onCycleFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("camera_close_button"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.camera_close),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (!isRecording) {
                Surface(
                    onClick = onOpenSoundPicker,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = if (selectedSound.isNotBlank()) CyberAqua.copy(alpha = 0.7f)
                        else Color.White.copy(alpha = 0.16f),
                    ),
                    modifier = Modifier.testTag("camera_add_sound_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (selectedSound.isNotBlank()) CyberAqua else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = selectedSound.ifBlank { stringResource(R.string.add_sound) },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        IconButton(
            onClick = onCycleFilter,
            modifier = Modifier.testTag("camera_effects_button"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f))
                    .border(
                        width = 2.dp,
                        brush = SparkleRingBrush,
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.camera_effects),
                    tint = if (activeFilter != CameraFilterPreset.NONE) CyberAqua else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun CameraToolRail(
    isShortMode: Boolean,
    maxDurationSec: Int,
    timerSec: Int,
    speedFactor: Float,
    flashEnabled: Boolean,
    canUseFlash: Boolean,
    showGrid: Boolean,
    activeFilter: CameraFilterPreset,
    expanded: Boolean,
    onFlipCamera: () -> Unit,
    onCycleTimer: () -> Unit,
    onToggleDuration: () -> Unit,
    onCycleFilter: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Black.copy(alpha = 0.44f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            ToolRailIconButton(
                icon = Icons.Rounded.Cameraswitch,
                contentDescription = stringResource(R.string.camera_flip),
                onClick = onFlipCamera,
                tag = "camera_flip_button",
            )
            ToolRailIconButton(
                icon = Icons.Rounded.Timer,
                badge = if (timerSec > 0) "${timerSec}s" else null,
                active = timerSec > 0,
                contentDescription = stringResource(R.string.camera_timer),
                onClick = onCycleTimer,
                tag = "camera_timer_button",
            )
            if (isShortMode) {
                ToolRailTextButton(
                    text = "${maxDurationSec}s",
                    active = maxDurationSec == 60,
                    contentDescription = stringResource(R.string.camera_duration),
                    onClick = onToggleDuration,
                    tag = "camera_duration_button",
                )
            }
            ToolRailIconButton(
                icon = Icons.Rounded.AutoAwesome,
                active = activeFilter != CameraFilterPreset.NONE,
                contentDescription = stringResource(R.string.camera_effects),
                onClick = onCycleFilter,
                tag = "camera_rail_filter_button",
            )
            ToolRailTextButton(
                text = formatSpeedLabel(speedFactor),
                active = speedFactor != 1f,
                contentDescription = stringResource(R.string.camera_speed),
                onClick = onCycleSpeed,
                tag = "camera_speed_button",
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (canUseFlash) {
                        ToolRailIconButton(
                            icon = if (flashEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            active = flashEnabled,
                            contentDescription = stringResource(R.string.camera_flash),
                            onClick = onToggleFlash,
                            tag = "camera_flash_button",
                        )
                    }
                    ToolRailIconButton(
                        icon = Icons.Rounded.GridOn,
                        active = showGrid,
                        contentDescription = stringResource(R.string.camera_grid),
                        onClick = onToggleGrid,
                        tag = "camera_grid_button",
                    )
                }
            }

            IconButton(
                onClick = onToggleExpanded,
                modifier = Modifier.testTag("camera_rail_expand_button"),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp
                    else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse tools" else "More tools",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun ToolRailIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String,
    active: Boolean = false,
    badge: String? = null,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) CyberAqua else Color.White,
                modifier = Modifier.size(23.dp),
            )
            if (badge != null) {
                Text(
                    text = badge,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyberAqua,
                )
            }
        }
    }
}

@Composable
private fun ToolRailTextButton(
    text: String,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String,
    active: Boolean = false,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (active) CyberAqua else Color.White,
            maxLines = 1,
        )
    }
}

@Composable
internal fun CameraModeSwitcherBar(
    currentMode: CreatorMode,
    enabled: Boolean,
    onModeSelected: (CreatorMode) -> Unit,
    modifier: Modifier = Modifier,
    isLiveLocked: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CreatorMode.entries.forEach { mode ->
            val selected = mode == currentMode
            val showLock = mode == CreatorMode.LIVE && isLiveLocked
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent
                    )
                    .clickable(enabled = enabled) { onModeSelected(mode) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("camera_mode_${mode.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(mode.labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.56f),
                        maxLines = 1,
                    )
                    if (showLock) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.live_locked_title),
                            tint = if (selected) CoralRose else Color.White.copy(alpha = 0.52f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SoundPickerBottomSheet(
    selectedSound: String,
    onDismiss: () -> Unit,
    onSelectSound: (String) -> Unit,
) {
    var customSound by remember(selectedSound) {
        mutableStateOf(if (selectedSound in PresetCreatorSounds) "" else selectedSound)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ObsidianSurface,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.sound_picker_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = customSound,
                    onValueChange = { if (it.length <= 80) customSound = it },
                    placeholder = { Text("Type custom sound name...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberAqua,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceVariant,
                        unfocusedContainerColor = ObsidianSurfaceVariant,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSelectSound(customSound.trim()) },
                    enabled = customSound.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberAqua,
                        contentColor = ObsidianSurface,
                    ),
                    modifier = Modifier.height(52.dp),
                ) {
                    Text("Use", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PresetCreatorSounds.forEach { sound ->
                val isSelected = sound == selectedSound
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) CoralRose.copy(alpha = 0.16f) else Color.Transparent
                        )
                        .clickable { onSelectSound(sound) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (isSelected) CoralRose else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = sound,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = CoralRose,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatSpeedLabel(speed: Float): String {
    return if (speed == 1f) "1x"
    else if (speed == 2f) "2x"
    else "${speed}x"
}
