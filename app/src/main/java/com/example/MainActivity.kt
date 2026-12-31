package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.ContentFormat
import com.example.data.TingTongRepository
import com.example.data.UiState
import com.example.ui.AuthScreen
import com.example.ui.CameraCreatorScreen
import com.example.ui.DiscoverScreen
import com.example.ui.HomeFeedScreen
import com.example.ui.ProfileScreen
import com.example.ui.TingTongViewModel
import com.example.ui.UploadReelScreen
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CyberAqua
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TingTongTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            TingTongTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            // Let the first Compose frame commit before starting CredentialManager IPC.
            withFrameNanos { }
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            TingTongMainShell(
                firebaseUser = user,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null },
                    )
                },
            )
        }
    }
}

enum class MainDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    DISCOVER(R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore),
    UPLOAD(R.string.nav_upload, Icons.Rounded.Add, Icons.Rounded.Add),
    SAVED(R.string.nav_saved, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline),
}

@Composable
private fun TingTongMainShell(
    firebaseUser: FirebaseUser,
    onSignOut: () -> Unit,
) {
    val uid = firebaseUser.uid
    val viewModel: TingTongViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TingTongViewModel(
                    repository = TingTongRepository(db),
                    currentUserId = uid,
                    firebaseUser = firebaseUser,
                )
            }
        },
    )

    var currentDestination by remember { mutableStateOf(MainDestination.HOME) }
    var previousDestination by remember { mutableStateOf(MainDestination.HOME) }
    var openSearchFocused by remember { mutableStateOf(false) }
    var showCameraCreator by remember { mutableStateOf(false) }
    var pendingUploadFormat by remember { mutableStateOf(ContentFormat.SHORT) }
    var pendingUploadUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUploadUrlMode by remember { mutableStateOf(false) }
    var pendingUploadMusic by remember { mutableStateOf("") }
    val snackMessage by viewModel.snackMessage.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val currentFollowersCount = (profileState as? UiState.Success)?.data?.followersCount ?: 0L
    val snackbarHostState = remember { SnackbarHostState() }

    val openUploadDetails: (ContentFormat, Uri?, Boolean, String) -> Unit = { format, uri, urlMode, music ->
        if (currentDestination != MainDestination.UPLOAD) {
            previousDestination = currentDestination
        }
        pendingUploadFormat = format
        pendingUploadUri = uri
        pendingUploadUrlMode = urlMode
        pendingUploadMusic = music
        showCameraCreator = false
        currentDestination = MainDestination.UPLOAD
    }

    val openCameraCreator: () -> Unit = {
        if (currentDestination != MainDestination.UPLOAD) {
            previousDestination = currentDestination
        }
        showCameraCreator = true
    }

    val navigateTo: (MainDestination) -> Unit = { dest ->
        if (dest == MainDestination.UPLOAD) {
            openCameraCreator()
        } else {
            showCameraCreator = false
            currentDestination = dest
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnack()
        }
    }

    if (!showCameraCreator && currentDestination != MainDestination.HOME && currentDestination != MainDestination.UPLOAD) {
        BackHandler { currentDestination = MainDestination.HOME }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianSurface,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            bottomBar = {
                if (!useRail && !showCameraCreator && currentDestination != MainDestination.UPLOAD) {
                    TingTongBottomBar(
                        current = currentDestination,
                        onSelect = navigateTo,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !showCameraCreator && currentDestination != MainDestination.UPLOAD) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = if (dest == MainDestination.UPLOAD) CoralRose else CyberAqua,
                                    selectedTextColor = Color.White,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                    indicatorColor = CoralRose.copy(alpha = 0.2f),
                                ),
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        MainDestination.HOME -> HomeFeedScreen(
                            viewModel = viewModel,
                            isScreenActive = !showCameraCreator,
                            onNavigateToUpload = openCameraCreator,
                            onNavigateToSearch = {
                                openSearchFocused = true
                                currentDestination = MainDestination.DISCOVER
                            },
                        )
                        MainDestination.DISCOVER -> DiscoverScreen(
                            viewModel = viewModel,
                            onlySaved = false,
                            autoFocusSearch = openSearchFocused,
                            onAutoFocusConsumed = { openSearchFocused = false },
                        )
                        MainDestination.UPLOAD -> UploadReelScreen(
                            viewModel = viewModel,
                            initialFormat = pendingUploadFormat,
                            initialVideoUri = pendingUploadUri,
                            initialUrlMode = pendingUploadUrlMode,
                            initialMusicTrack = pendingUploadMusic,
                            onCancel = {
                                pendingUploadUri = null
                                pendingUploadUrlMode = false
                                pendingUploadMusic = ""
                                currentDestination = previousDestination
                            },
                            onReelPublished = {
                                pendingUploadUri = null
                                pendingUploadUrlMode = false
                                pendingUploadMusic = ""
                                currentDestination = MainDestination.HOME
                            },
                        )
                        MainDestination.SAVED -> DiscoverScreen(
                            viewModel = viewModel,
                            onlySaved = true,
                        )
                        MainDestination.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            onSignOutClick = onSignOut,
                            onNavigateToUpload = openCameraCreator,
                        )
                    }
                }
            }
        }
    }

    if (showCameraCreator) {
        CameraCreatorScreen(
            followersCount = currentFollowersCount,
            onClose = { showCameraCreator = false },
            onMediaReady = { format, uri, urlMode, sound ->
                openUploadDetails(format, uri, urlMode, sound)
            },
        )
    }
}

@Composable
private fun TingTongBottomBar(
    current: MainDestination,
    onSelect: (MainDestination) -> Unit,
) {
    Surface(
        color = ObsidianBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MainDestination.entries.forEach { dest ->
                    if (dest == MainDestination.UPLOAD) {
                        UploadCenterButton(
                            onClick = { onSelect(dest) },
                            modifier = Modifier.testTag("nav_upload"),
                        )
                    } else {
                        val selected = current == dest
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(dest) }
                                .testTag("nav_${dest.name.lowercase()}"),
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = stringResource(dest.labelRes),
                                tint = if (selected) Color.White else TextMuted,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = stringResource(dest.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadCenterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 64.dp, height = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        // Chromatic cyan offset layer
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 32.dp)
                .offset(x = (-4).dp)
                .background(CyberAqua, RoundedCornerShape(10.dp))
        )
        // Chromatic coral offset layer
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 32.dp)
                .offset(x = 4.dp)
                .background(CoralRose, RoundedCornerShape(10.dp))
        )
        // Crisp center plus pill
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 44.dp, height = 32.dp)
                .background(Color.White, RoundedCornerShape(10.dp)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.nav_upload),
                tint = ObsidianBackground,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
