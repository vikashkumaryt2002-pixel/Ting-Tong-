package com.example.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Subject
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.R
import com.example.data.ContentFormat
import com.example.data.ReelCategory
import com.example.data.ReelVisibility
import com.example.data.extractHashtags
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class LocalVideoPreview(
    val thumbnail: Bitmap? = null,
    val durationSec: Long = 0L,
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun UploadReelScreen(
    viewModel: TingTongViewModel,
    initialFormat: ContentFormat = ContentFormat.VIDEO,
    initialVideoUri: Uri? = null,
    initialUrlMode: Boolean = false,
    initialMusicTrack: String = "",
    onCancel: () -> Unit = {},
    onReelPublished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()

    var selectedFormat by remember(initialFormat) { mutableStateOf(initialFormat) }
    var pickedVideoUri by remember(initialVideoUri) { mutableStateOf(initialVideoUri) }
    var useUrlMode by remember(initialUrlMode) { mutableStateOf(initialUrlMode) }
    var remoteUrl by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }
    var musicTrack by remember(initialMusicTrack) { mutableStateOf(initialMusicTrack) }
    var category by remember { mutableStateOf(ReelCategory.TRENDING) }
    var visibility by remember { mutableStateOf(ReelVisibility.PUBLIC) }
    var showVisibilitySheet by remember { mutableStateOf(false) }
    var previewInfo by remember { mutableStateOf(LocalVideoPreview()) }

    BackHandler(enabled = !isPublishing, onBack = onCancel)

    val combinedCaption = remember(titleText, descriptionText) {
        listOf(titleText.trim(), descriptionText.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n")
            .take(300)
    }
    val parsedHashtags = remember(combinedCaption) { extractHashtags(combinedCaption) }
    val hasValidMedia = pickedVideoUri != null || (useUrlMode && remoteUrl.trim().startsWith("https://"))

    // Extract real thumbnail & duration asynchronously on Dispatchers.IO
    LaunchedEffect(pickedVideoUri) {
        val uri = pickedVideoUri
        if (uri == null) {
            previewInfo = LocalVideoPreview()
            return@LaunchedEffect
        }
        previewInfo = withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                LocalVideoPreview(thumbnail = frame, durationSec = (durationMs / 1000L).coerceAtLeast(0L))
            } catch (_: Exception) {
                LocalVideoPreview()
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedVideoUri = uri
            useUrlMode = false
        }
    }

    val doPublish = {
        viewModel.publishReel(
            context = context,
            pickedVideoUri = pickedVideoUri,
            remoteHttpsUrl = if (useUrlMode) remoteUrl else "",
            caption = combinedCaption,
            musicTrack = musicTrack,
            category = category,
            visibility = visibility,
            contentFormat = selectedFormat,
            onPublished = {
                pickedVideoUri = null
                remoteUrl = ""
                titleText = ""
                descriptionText = ""
                musicTrack = ""
                onReelPublished()
            },
        )
    }

    val bgPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_app_backdrop_v2_1798636515214)
    } else null

    val accent = if (selectedFormat == ContentFormat.SHORT) CoralRose else CyberAqua
    val buttonContentColor = if (selectedFormat == ContentFormat.SHORT) Color.White else ObsidianBackground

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
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            // YouTube-style Top App Bar: Back + "Add details" + pill "Upload"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCancel,
                    enabled = !isPublishing,
                    modifier = Modifier.testTag("upload_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Text(
                    text = if (selectedFormat == ContentFormat.SHORT)
                        stringResource(R.string.create_short_details_title)
                    else stringResource(R.string.add_details_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = doPublish,
                    enabled = !isPublishing && hasValidMedia,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = buttonContentColor,
                        disabledContainerColor = ObsidianSurfaceVariant,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("upload_top_submit_button"),
                ) {
                    Text(
                        text = stringResource(R.string.upload_cta),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (isPublishing) {
                LinearProgressIndicator(
                    color = accent,
                    trackColor = ObsidianSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.65f))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                ) {
                    // Channel / Creator Header Row + tap-to-toggle Format pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val photoUrl = viewModel.currentPhotoUrl()
                        if (photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Channel avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = viewModel.currentDisplayName().firstOrNull()?.uppercaseChar()?.toString() ?: "T",
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = viewModel.currentDisplayName(),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = viewModel.currentHandle(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }

                        // Compact Format toggle pill (Short <-> Video)
                        Surface(
                            onClick = {
                                selectedFormat = if (selectedFormat == ContentFormat.SHORT) {
                                    ContentFormat.VIDEO
                                } else ContentFormat.SHORT
                            },
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                            modifier = Modifier.testTag("upload_format_toggle_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (selectedFormat == ContentFormat.SHORT)
                                        Icons.Rounded.Bolt else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = selectedFormat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    // YouTube-style Thumbnail + Title Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (selectedFormat == ContentFormat.SHORT) 96.dp else 132.dp)
                                .aspectRatio(if (selectedFormat == ContentFormat.SHORT) 9f / 16f else 16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurfaceVariant)
                                .clickable {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                                .testTag("pick_video_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = previewInfo.thumbnail
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected video thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (useUrlMode && remoteUrl.startsWith("https://"))
                                            Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = if (useUrlMode) "URL" else "Select",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }

                            if (previewInfo.durationSec > 0L) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp),
                                ) {
                                    val mins = previewInfo.durationSec / 60L
                                    val secs = previewInfo.durationSec % 60L
                                    Text(
                                        text = "$mins:${secs.toString().padStart(2, '0')}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BasicTextField(
                                value = titleText,
                                onValueChange = { if (it.length <= 100) titleText = it },
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("upload_caption_input"),
                                decorationBox = { innerTextField ->
                                    Box {
                                        if (titleText.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.title_hint),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextMuted,
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                            )
                            Text(
                                text = "${titleText.length}/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(
                                        text = if (pickedVideoUri == null) "Gallery"
                                        else stringResource(R.string.change_video_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        useUrlMode = !useUrlMode
                                        if (useUrlMode) pickedVideoUri = null
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (useUrlMode) CyberAqua else ObsidianBorder,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("toggle_url_mode_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = if (useUrlMode) CyberAqua else TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "URL",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (useUrlMode) CyberAqua else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = useUrlMode) {
                        OutlinedTextField(
                            value = remoteUrl,
                            onValueChange = { remoteUrl = it },
                            label = { Text(stringResource(R.string.or_paste_url)) },
                            placeholder = { Text("https://example.com/video.mp4") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberAqua,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedContainerColor = ObsidianSurface.copy(alpha = 0.9f),
                                unfocusedContainerColor = ObsidianSurface.copy(alpha = 0.9f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .testTag("remote_url_input"),
                        )
                    }

                    HorizontalDivider(
                        color = ObsidianBorder.copy(alpha = 0.5f),
                        modifier = Modifier.padding(top = 8.dp),
                    )

                    // Row 1: Description & Hashtags
                    MetadataRow(
                        icon = Icons.Rounded.Subject,
                        label = "Description",
                    ) {
                        BasicTextField(
                            value = descriptionText,
                            onValueChange = { if (it.length <= 200) descriptionText = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(CyberAqua),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_description_input"),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (descriptionText.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.description_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        if (parsedHashtags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                parsedHashtags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CyberAqua.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberAqua,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.4f))

                    // Row 2: Visibility selector (opens YouTube-style bottom sheet)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVisibilitySheet = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("upload_visibility_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Icon(
                            imageVector = if (visibility == ReelVisibility.PUBLIC)
                                Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (visibility == ReelVisibility.PUBLIC) CyberAqua else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.visibility_label),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = visibility.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary,
                        )
                    }

                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.4f))

                    // Row 3: Sound / Music
                    MetadataRow(
                        icon = Icons.Rounded.MusicNote,
                        label = stringResource(R.string.music_label),
                    ) {
                        BasicTextField(
                            value = musicTrack,
                            onValueChange = { if (it.length <= 80) musicTrack = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(CyberAqua),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_music_input"),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (musicTrack.isEmpty()) {
                                        Text(
                                            text = "Original Sound · ${viewModel.currentDisplayName()}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                    }

                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.4f))

                    // Row 4: Category chips
                    MetadataRow(
                        icon = Icons.Rounded.Category,
                        label = stringResource(R.string.category_label),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ReelCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = buttonContentColor,
                                        containerColor = ObsidianSurfaceVariant,
                                        labelColor = TextSecondary,
                                    ),
                                    border = null,
                                )
                            }
                        }
                    }

                    // Honest on-device storage note
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = CyberAqua,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Gallery videos are stored privately on-device (up to 150 MB for HD/4K) while details sync to Cloud Firestore. Use an HTTPS MP4 URL for cross-device streaming.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            // Sticky YouTube-style bottom Upload action bar
            Surface(
                color = ObsidianSurface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = doPublish,
                        enabled = !isPublishing && hasValidMedia,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = buttonContentColor,
                            disabledContainerColor = ObsidianSurfaceVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(52.dp)
                            .testTag("publish_reel_button"),
                    ) {
                        if (isPublishing) {
                            CircularProgressIndicator(
                                color = buttonContentColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Uploading...", fontWeight = FontWeight.Bold)
                        } else {
                            Text(
                                text = if (selectedFormat == ContentFormat.SHORT)
                                    stringResource(R.string.publish_short)
                                else stringResource(R.string.publish_video),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVisibilitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showVisibilitySheet = false },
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
                    text = stringResource(R.string.set_visibility),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                ReelVisibility.entries.forEach { vis ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                visibility = vis
                                showVisibilitySheet = false
                            }
                            .padding(horizontal = 6.dp, vertical = 12.dp)
                            .testTag("visibility_option_${vis.wireValue}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(
                            selected = visibility == vis,
                            onClick = {
                                visibility = vis
                                showVisibilitySheet = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = CyberAqua),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vis.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (vis == ReelVisibility.PUBLIC)
                                    stringResource(R.string.visibility_public_desc)
                                else stringResource(R.string.visibility_private_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(
    icon: ImageVector,
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            content()
        }
    }
}
