package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextSecondary

private data class PolicySection(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val accent: Color,
)

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val sections = listOf(
        PolicySection(
            icon = Icons.Rounded.AccountCircle,
            title = "1. Information We Collect",
            body = "When you sign in with Google, Ting Tong uses your basic account identifier, display name, and profile photo to create your creator profile. Any display name, @handle, bio, captions, comments, likes, and bookmarks you submit are saved to your account. We do not store your email address, phone number, or physical address in publicly readable profiles.",
            accent = CyberAqua,
        ),
        PolicySection(
            icon = Icons.Rounded.PermMedia,
            title = "2. Videos, Photos & Permissions",
            body = "Ting Tong uses the Android Photo Picker when you choose a reel video from your gallery, so it never requests broad storage or gallery permissions. Videos selected from your device are stored privately inside app-internal storage (up to 80 MB each), while reel metadata (caption, hashtags, sound title, category, visibility) syncs to Cloud Firestore. If you paste an HTTPS MP4 URL, the video is streamed directly over an encrypted connection.",
            accent = CoralRose,
        ),
        PolicySection(
            icon = Icons.Rounded.CloudDone,
            title = "3. Cloud Services & Third Parties",
            body = "Ting Tong relies on Google Firebase Authentication and Cloud Firestore to manage sign-in sessions and store reels, profiles, likes, saved bookmarks, and comments securely. Streaming sample videos and user-provided HTTPS video links are played using AndroidX Media3 over HTTPS. We never sell your personal information to advertisers or third-party data brokers.",
            accent = CyberAqua,
        ),
        PolicySection(
            icon = Icons.Rounded.Lock,
            title = "4. Visibility & Security Controls",
            body = "You control whether each uploaded reel is Public (discoverable by signed-in Ting Tong users) or Only Me (visible solely to your account). Database security rules enforce strict ownership checks so only you can edit your profile, manage your liked/saved lists, or delete reels you created.",
            accent = CoralRose,
        ),
        PolicySection(
            icon = Icons.Rounded.DeleteSweep,
            title = "5. Your Rights & Data Deletion",
            body = "You can delete any reel you uploaded directly from the feed or your Profile screen, which also removes its local copy from your device. You may edit your profile details or sign out at any time from the Profile screen, clearing your active Credential Manager session.",
            accent = CyberAqua,
        ),
        PolicySection(
            icon = Icons.Rounded.VerifiedUser,
            title = "6. Children's Privacy",
            body = "Ting Tong is not intended for children under 13 years of age. We do not knowingly collect personal information from children under 13. If you believe a child has created an account, please remove the content or contact the app publisher through the store listing.",
            accent = CoralRose,
        ),
        PolicySection(
            icon = Icons.Rounded.Policy,
            title = "7. Policy Updates & Contact",
            body = "We may update this Privacy Policy as Ting Tong adds new features (such as additional login providers or cloud video hosting). Continued use of the app after updates means you accept the revised policy. For questions or privacy requests, please use the developer contact information provided on the app's store listing.",
            accent = CyberAqua,
        ),
    )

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
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("privacy_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.privacy_back),
                    tint = Color.White,
                )
            }
            Text(
                text = stringResource(R.string.privacy_policy_title),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }

        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.7f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero summary banner
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(CyberAqua.copy(alpha = 0.6f), CoralRose.copy(alpha = 0.6f))
                        ),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(CoralRose, CyberAqua))
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GppGood,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Ting Tong Privacy & Policy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = stringResource(R.string.privacy_last_updated),
                                style = MaterialTheme.typography.bodySmall,
                                color = CyberAqua,
                            )
                            Text(
                                text = "Your privacy matters. Here is a clear summary of how Ting Tong handles your account, reels, and preferences.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                sections.forEach { section ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(section.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = section.icon,
                                        contentDescription = null,
                                        tint = section.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "By using Ting Tong, you agree to these terms and our responsible community guidelines. Avoid uploading harmful, copyrighted, or unlawful content.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
    }
}
