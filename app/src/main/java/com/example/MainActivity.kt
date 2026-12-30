package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.NovaMusicViewModel
import com.example.ui.screens.AddMusicWizardScreen
import com.example.ui.screens.NovaDrawerContent
import com.example.ui.screens.PermissionSettingsDialog
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SwipeTutorialOverlay
import com.example.ui.theme.NovaMusicTheme
import com.example.ui.theme.NovaRedPrimary
import com.example.ui.theme.NovaWhite
import com.example.util.AudioPermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb(),
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb(),
            ),
        )
        setContent {
            NovaMusicTheme {
                NovaMusicApp()
            }
        }
    }
}

@Composable
private fun NovaMusicApp(
    viewModel: NovaMusicViewModel = viewModel(),
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val currentTrack by viewModel.currentTrack.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val wizardState by viewModel.wizardState.collectAsStateWithLifecycle()
    val previewPlayback by viewModel.previewPlayback.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val permissionDeniedMessage = stringResource(R.string.permission_audio_denied_snackbar)

    var hasPromptedPermission by remember { mutableStateOf(false) }
    var isPermanentlyDenied by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var openWizardOnResumeIfGranted by remember { mutableStateOf(false) }
    var showTutorialOverlay by remember { mutableStateOf(false) }
    var hasRequestedNotificationPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.syncNotification()
        }
    }

    val ensureNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRequestedNotificationPermission) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                hasRequestedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val actuallyGranted = granted || AudioPermissionHelper.hasAudioPermission(context)
        if (actuallyGranted) {
            isPermanentlyDenied = false
            // Proceed straight into Add Music wizard right after granting permission
            viewModel.openAddMusicWizard()
        } else {
            val permanentlyBlocked = hasPromptedPermission && !AudioPermissionHelper.shouldShowRationale(activity)
            isPermanentlyDenied = permanentlyBlocked
            if (permanentlyBlocked) {
                showSettingsDialog = true
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(permissionDeniedMessage)
                }
            }
        }
    }

    // Automatically open Add Music wizard if user enables permission from Settings and returns
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = AudioPermissionHelper.hasAudioPermission(context)
                    if (granted) {
                        isPermanentlyDenied = false
                        if (openWizardOnResumeIfGranted) {
                            openWizardOnResumeIfGranted = false
                            viewModel.openAddMusicWizard()
                        }
                    } else {
                        openWizardOnResumeIfGranted = false
                    }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                -> viewModel.savePlaybackMemory()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Ask once for notification permission on Android 13+ as soon as playback starts
    LaunchedEffect(playback.isPlaying) {
        if (playback.isPlaying) {
            ensureNotificationPermissionIfNeeded()
        }
    }

    val handleNewMusicClick: () -> Unit = {
        coroutineScope.launch { drawerState.close() }
        if (AudioPermissionHelper.hasAudioPermission(context)) {
            // Permission already granted — open wizard silently with no popup
            viewModel.openAddMusicWizard()
        } else if (isPermanentlyDenied) {
            showSettingsDialog = true
        } else {
            // First-time or not yet granted — request audio file permission right now
            hasPromptedPermission = true
            audioPermissionLauncher.launch(AudioPermissionHelper.requiredAudioPermission())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !wizardState.isOpen && !showTutorialOverlay,
            drawerContent = {
                NovaDrawerContent(
                    trackCount = playlist.size,
                    drawerState = drawerState,
                    onNewMusic = handleNewMusicClick,
                    onOpenTutorial = {
                        coroutineScope.launch { drawerState.close() }
                        showTutorialOverlay = true
                    },
                )
            },
        ) {
            PlayerScreen(
                playlist = playlist,
                currentTrack = currentTrack,
                playback = playback,
                onOpenMenu = {
                    coroutineScope.launch { drawerState.open() }
                },
                onTogglePlayPause = {
                    ensureNotificationPermissionIfNeeded()
                    viewModel.togglePlayPause()
                },
                onRestart = {
                    ensureNotificationPermissionIfNeeded()
                    viewModel.restartTrack()
                },
                onToggleLoop = viewModel::toggleLoop,
                onSeek = viewModel::seekTo,
                onSelectTrack = { track ->
                    ensureNotificationPermissionIfNeeded()
                    viewModel.playTrack(track)
                },
                onDeleteTrack = viewModel::deleteTrack,
            )
        }

        // Fullscreen step-by-step Add Music Wizard overlay (launched only via + New Music)
        AnimatedVisibility(
            visible = wizardState.isOpen,
            enter = slideInVertically(tween(300)) { it / 4 } + fadeIn(tween(240)),
            exit = slideOutVertically(tween(240)) { it / 4 } + fadeOut(tween(200)),
        ) {
            AddMusicWizardScreen(
                state = wizardState,
                previewState = previewPlayback,
                onAudioPicked = viewModel::onAudioFileSelected,
                onPreviewDeviceSong = viewModel::onDeviceSongTappedForPreview,
                onUploadDeviceSong = viewModel::onDeviceSongUploadClicked,
                onRefreshDeviceSongs = viewModel::refreshDeviceSongs,
                onSongTitleChanged = viewModel::onSongTitleChanged,
                onCoverPicked = viewModel::onCoverImageSelected,
                onRemoveCover = viewModel::removeCoverImage,
                onBack = viewModel::onWizardBack,
                onNext = viewModel::onWizardNext,
                onSkip = viewModel::onWizardSkip,
                onClose = viewModel::closeAddMusicWizard,
            )
        }

        AnimatedVisibility(
            visible = showTutorialOverlay,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
        ) {
            SwipeTutorialOverlay(
                onDismiss = { showTutorialOverlay = false },
            )
        }

        if (showSettingsDialog) {
            PermissionSettingsDialog(
                onOpenSettings = {
                    showSettingsDialog = false
                    openWizardOnResumeIfGranted = true
                    AudioPermissionHelper.openAppSettings(context)
                },
                onDismiss = { showSettingsDialog = false },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = NovaRedPrimary,
                contentColor = NovaWhite,
            )
        }
    }
}
