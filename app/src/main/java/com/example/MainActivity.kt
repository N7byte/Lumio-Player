package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LumioThemeMode
import com.example.ui.components.GlassSurface
import com.example.ui.components.LumioBackdrop
import com.example.ui.components.LumioGlassBottomBar
import com.example.ui.components.LumioGlassSideRail
import com.example.ui.components.LumioTab
import com.example.ui.screens.CastBottomSheetOverlay
import com.example.ui.screens.FoldersAndLibraryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LumioSplashScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsAndToolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LumioTheme
import com.example.viewmodel.LumioViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: LumioViewModel by viewModels()
    private var isPlayerActive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val videos by viewModel.filteredVideos.collectAsStateWithLifecycle()
            val allVideos by viewModel.publicVideos.collectAsStateWithLifecycle()
            val vaultVideos by viewModel.vaultVideos.collectAsStateWithLifecycle()
            val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
            val favorites by viewModel.favorites.collectAsStateWithLifecycle()
            val history by viewModel.history.collectAsStateWithLifecycle()
            val folders by viewModel.folders.collectAsStateWithLifecycle()
            val playlists by viewModel.playlists.collectAsStateWithLifecycle()
            val downloads by viewModel.downloads.collectAsStateWithLifecycle()
            val castState by viewModel.castState.collectAsStateWithLifecycle()
            val playerState by viewModel.playerState.collectAsStateWithLifecycle()
            val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
            val sortField by viewModel.sortField.collectAsStateWithLifecycle()
            val sortAscending by viewModel.sortAscending.collectAsStateWithLifecycle()
            val wifiUrl by viewModel.wifiServerUrl.collectAsStateWithLifecycle()
            val onlineSubtitles by viewModel.onlineSubtitles.collectAsStateWithLifecycle()
            val toolMsg by viewModel.toolStatusMessage.collectAsStateWithLifecycle()
            val isLowBattery by viewModel.isLowBattery.collectAsStateWithLifecycle()
            val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()

            var showSplash by remember { mutableStateOf(true) }
            var activeTab by remember { mutableStateOf(LumioTab.HOME) }
            var showPlayer by remember { mutableStateOf(false) }
            var showCastSheet by remember { mutableStateOf(false) }

            isPlayerActive = showPlayer

            // Match system status/nav bar icon polarity to Light Mode vs Player/Dark Mode
            val useLightStatusIcons = settings.themeMode == LumioThemeMode.FROSTED_LIGHT && !showPlayer
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = useLightStatusIcons
                controller.isAppearanceLightNavigationBars = useLightStatusIcons
            }

            LumioTheme(
                themeMode = settings.themeMode,
                accentPreset = settings.accentPreset
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Main app underneath with smooth scale-in reveal as splash fades out
                    AnimatedVisibility(
                        visible = !showSplash,
                        enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.94f, animationSpec = tween(420)),
                        exit = fadeOut(tween(220))
                    ) {
                        LumioBackdrop {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val isLandscape = maxWidth > maxHeight

                                val tabContent: @Composable (Modifier) -> Unit = { contentMod ->
                                    Box(modifier = contentMod) {
                                        AnimatedContent(
                                            targetState = activeTab,
                                            transitionSpec = {
                                                if (settings.reduceAnimations) {
                                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                                } else {
                                                    (fadeIn(tween(240)) + slideInHorizontally { it / 16 }) togetherWith
                                                        (fadeOut(tween(200)) + slideOutHorizontally { -it / 16 })
                                                }
                                            },
                                            label = "main_tab_transition"
                                        ) { tab ->
                                            when (tab) {
                                                LumioTab.HOME -> HomeScreen(
                                                    videos = videos,
                                                    continueWatching = continueWatching,
                                                    searchQuery = searchQuery,
                                                    reduceAnimations = settings.reduceAnimations || isLowBattery,
                                                    onSearchQueryChange = viewModel::setSearchQuery,
                                                    onPlayVideo = { video ->
                                                        viewModel.playVideo(video, videos)
                                                        showPlayer = true
                                                    },
                                                    onToggleFavorite = viewModel::toggleFavorite,
                                                    onImportUris = viewModel::importLocalVideos,
                                                    onImportFolderTree = viewModel::importFolderTree,
                                                    onRefreshScan = viewModel::refreshDeviceVideos,
                                                    onAddNetworkStream = { title, url ->
                                                        viewModel.addNetworkStream(title, url, playNow = true)
                                                        showPlayer = true
                                                    },
                                                    onOpenFolders = { activeTab = LumioTab.FOLDERS }
                                                )

                                                LumioTab.FOLDERS -> FoldersAndLibraryScreen(
                                                    videos = videos,
                                                    vaultVideos = vaultVideos,
                                                    folders = folders,
                                                    playlists = playlists,
                                                    sortField = sortField,
                                                    sortAscending = sortAscending,
                                                    vaultUnlocked = vaultUnlocked,
                                                    kidsModeEnabled = settings.kidsModeEnabled,
                                                    onSortChange = viewModel::setSort,
                                                    onPlayVideo = { video, queue ->
                                                        viewModel.playVideo(video, queue)
                                                        showPlayer = true
                                                    },
                                                    onImportUris = viewModel::importLocalVideos,
                                                    onImportFolderTree = viewModel::importFolderTree,
                                                    onRefreshScan = viewModel::refreshDeviceVideos,
                                                    onAddNetworkStream = { title, url ->
                                                        viewModel.addNetworkStream(title, url, playNow = true)
                                                        showPlayer = true
                                                    },
                                                    onRenameVideo = viewModel::renameVideo,
                                                    onDeleteVideos = viewModel::deleteVideos,
                                                    onMoveToVault = viewModel::moveToVault,
                                                    onAddToPlaylist = viewModel::addVideosToPlaylist,
                                                    onUnlockVaultPin = viewModel::unlockVaultWithPin,
                                                    onLockVault = viewModel::lockVault
                                                )

                                                LumioTab.PLAYLISTS -> PlaylistsAndToolsScreen(
                                                    allVideos = allVideos,
                                                    favorites = favorites,
                                                    history = history,
                                                    playlists = playlists,
                                                    downloads = downloads,
                                                    wifiServerUrl = wifiUrl,
                                                    toolStatusMessage = toolMsg,
                                                    onPlayVideo = { video, queue ->
                                                        viewModel.playVideo(video, queue)
                                                        showPlayer = true
                                                    },
                                                    onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                                    onDeletePlaylist = viewModel::deletePlaylist,
                                                    onStartDownload = viewModel::startOrResumeDownload,
                                                    onDeleteDownload = viewModel::deleteDownload,
                                                    onToggleWifiServer = viewModel::toggleWifiTransferServer,
                                                    onTrimClip = viewModel::exportTrimmedClip,
                                                    onExtractAudio = viewModel::extractAudio,
                                                    onClearToolMessage = viewModel::clearToolMessage
                                                )

                                                LumioTab.SETTINGS -> SettingsScreen(
                                                    settings = settings,
                                                    onUpdateSettings = viewModel::updateSettings,
                                                    onClearCache = viewModel::clearCache,
                                                    onExportBackup = viewModel::exportSettingsBackup,
                                                    onImportBackup = viewModel::importSettingsBackup,
                                                    onReplayIntro = { showSplash = true }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isLandscape) {
                                    // Adaptive Landscape NavigationRail + Content Split
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        LumioGlassSideRail(
                                            selectedTab = activeTab,
                                            onTabSelected = { activeTab = it }
                                        )
                                        tabContent(Modifier.weight(1f).fillMaxSize())
                                    }
                                } else {
                                    // Portrait Content + Floating Bottom Glass Nav
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        tabContent(Modifier.fillMaxSize())
                                        LumioGlassBottomBar(
                                            selectedTab = activeTab,
                                            onTabSelected = { activeTab = it },
                                            reduceAnimations = settings.reduceAnimations || isLowBattery,
                                            modifier = Modifier.align(Alignment.BottomCenter)
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showPlayer,
                            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260)),
                            exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.94f, animationSpec = tween(200))
                        ) {
                            PlayerScreen(
                                exoPlayer = viewModel.exoPlayer,
                                state = playerState,
                                audioTelemetryFlow = viewModel.audioTelemetry,
                                settings = settings,
                                castState = castState,
                                onlineSubtitles = onlineSubtitles,
                                isLowBattery = isLowBattery,
                                onBack = {
                                    viewModel.pauseForNavigation()
                                    showPlayer = false
                                },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSeekTo = viewModel::seekTo,
                                onSeekBy = viewModel::seekBy,
                                onSetSpeed = viewModel::setSpeed,
                                onSetZoom = viewModel::setZoom,
                                onSetAspectRatio = viewModel::setAspectRatio,
                                onRotate90 = viewModel::rotateVideo90,
                                onFlipHorizontal = viewModel::toggleFlipHorizontal,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onSwitchDecoder = viewModel::switchDecoderMode,
                                onToggleLock = viewModel::toggleScreenLock,
                                onToggleRotationLock = viewModel::toggleRotationLock,
                                onSetAbA = viewModel::setAbLoopPointA,
                                onSetAbB = viewModel::setAbLoopPointB,
                                onClearAb = viewModel::clearAbLoop,
                                onStepFrame = viewModel::stepFrame,
                                onStartSleepTimer = viewModel::startSleepTimer,
                                onCaptureSnapshot = { bmp -> viewModel.captureScreenshot(bmp) },
                                onUpdateAudio = viewModel::updateAudioConfig,
                                onUpdateVideoEnhance = viewModel::updateVideoEnhancement,
                                onToggleSubtitles = viewModel::toggleSubtitleEnabled,
                                onImportSubtitleUri = viewModel::loadExternalSubtitleUri,
                                onSearchOnlineSubtitles = viewModel::searchOnlineSubtitles,
                                onUpdateSubtitleStyle = viewModel::setSubtitleStyle,
                                onSelectTrack = viewModel::selectTrack,
                                onOpenCastSheet = { showCastSheet = true },
                                onEnterPip = { enterLumioPipMode() }
                            )
                        }

                        AnimatedVisibility(
                            visible = showCastSheet,
                            enter = fadeIn(tween(220)),
                            exit = fadeOut(tween(180))
                        ) {
                            CastBottomSheetOverlay(
                                castState = castState,
                                currentVideo = playerState.currentVideo ?: allVideos.firstOrNull(),
                                onStartScan = viewModel::openCastScanner,
                                onEnablePreviewDevices = { viewModel.castManager.enableVirtualPreviewReceivers() },
                                onSelectDevice = viewModel::connectCastDevice,
                                onToggleRemotePlayPause = viewModel::togglePlayPause,
                                onSeekRemote = viewModel::seekTo,
                                onSetRemoteVolume = viewModel.castManager::setRemoteVolume,
                                onToggleRemoteSubtitles = viewModel.castManager::toggleRemoteSubtitle,
                                onDisconnectCast = viewModel::disconnectCast,
                                onDismiss = { showCastSheet = false }
                            )
                        }
                    }

                    // Cinematic app opening animation overlay with zoom-through exit
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(260)),
                        exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.14f, animationSpec = tween(420))
                    ) {
                        LumioSplashScreen(
                            isWarmStart = savedInstanceState != null,
                            introEnabled = settings.introAnimationAndSound,
                            reduceAnimations = settings.reduceAnimations || isLowBattery,
                            onPlayIntroSound = {
                                viewModel.soundPlayer.playIntroIfAllowed(settings.introAnimationAndSound)
                            },
                            onFinished = { showSplash = false }
                        )
                    }

                    playerState.toastMessage?.let { toast ->
                        LaunchedEffect(toast) {
                            delay(2500L)
                            viewModel.consumeToast()
                        }
                        GlassSurface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp, start = 24.dp, end = 24.dp),
                            shape = RoundedCornerShape(18.dp),
                            fillColor = Color(0xCC1B1646)
                        ) {
                            Text(
                                text = toast,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri: Uri = intent.data ?: return
            viewModel.importLocalVideos(listOf(uri))
        }
    }

    private fun enterLumioPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isPlayerActive && viewModel.playerState.value.isPlaying) {
            enterLumioPipMode()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isPlayerActive && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_SPACE -> {
                    viewModel.togglePlayPause()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.seekBy(10_000L)
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_REWIND,
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    viewModel.seekBy(-10_000L)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
