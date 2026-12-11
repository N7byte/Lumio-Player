package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.media.AudioManager
import android.os.Build
import android.view.TextureView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.AspectRatioMode
import com.example.data.model.AudioEqConfig
import com.example.data.model.DecoderMode
import com.example.data.model.LumioSettings
import com.example.data.model.SubtitleStyleConfig
import com.example.data.model.VideoEnhancementConfig
import com.example.data.repository.OnlineSubtitleResult
import com.example.media.AudioTelemetry
import com.example.media.CastSessionState
import com.example.ui.components.GlassSurface
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily
import com.example.viewmodel.PlayerUiState
import com.example.viewmodel.TrackOption
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private enum class GestureOverlayType { NONE, BRIGHTNESS, VOLUME, SEEK, TURBO_2X, DOUBLE_TAP }

@Composable
fun PlayerScreen(
    exoPlayer: ExoPlayer,
    state: PlayerUiState,
    audioTelemetryFlow: StateFlow<AudioTelemetry>,
    settings: LumioSettings,
    castState: CastSessionState,
    onlineSubtitles: List<OnlineSubtitleResult>,
    isLowBattery: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetZoom: (Float) -> Unit,
    onSetAspectRatio: (AspectRatioMode) -> Unit,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSwitchDecoder: (DecoderMode) -> Unit,
    onToggleLock: () -> Unit,
    onToggleRotationLock: () -> Unit,
    onSetAbA: () -> Unit,
    onSetAbB: () -> Unit,
    onClearAb: () -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCaptureSnapshot: (android.graphics.Bitmap?) -> Unit,
    onUpdateAudio: ((AudioEqConfig) -> AudioEqConfig) -> Unit,
    onUpdateVideoEnhance: ((VideoEnhancementConfig) -> VideoEnhancementConfig) -> Unit,
    onToggleSubtitles: () -> Unit,
    onImportSubtitleUri: (android.net.Uri) -> Unit,
    onSearchOnlineSubtitles: (String) -> Unit,
    onUpdateSubtitleStyle: (SubtitleStyleConfig) -> Unit,
    onSelectTrack: (Int, TrackOption) -> Unit,
    onOpenCastSheet: () -> Unit,
    onEnterPip: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val tokens = LocalLumioTokens.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    BackHandler(onBack = onBack)

    var showControls by remember { mutableStateOf(true) }
    var showSheet by remember { mutableStateOf(false) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }

    var overlayType by remember { mutableStateOf(GestureOverlayType.NONE) }
    var overlayText by remember { mutableStateOf("") }
    var overlayProgress by remember { mutableFloatStateOf(0.5f) }
    var doubleTapSideRight by remember { mutableStateOf(true) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.65f
        )
    }
    var volumeLevel by remember {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        mutableFloatStateOf(curVol.toFloat() / maxVol.toFloat())
    }

    // Auto-hide controls after 4 seconds while playing
    LaunchedEffect(showControls, state.isPlaying, showSheet, state.isLocked) {
        if (showControls && state.isPlaying && !showSheet && !isDraggingSeek) {
            delay(4200L)
            showControls = false
        }
    }

    // Clear gesture overlay shortly after interaction ends
    LaunchedEffect(overlayType, overlayText) {
        if (overlayType != GestureOverlayType.NONE && overlayType != GestureOverlayType.TURBO_2X) {
            delay(1100L)
            overlayType = GestureOverlayType.NONE
        }
    }

    // Apply rotation lock to Activity
    DisposableEffect(state.rotationLocked) {
        activity?.requestedOrientation = if (state.rotationLocked) {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val reduceAnim = settings.reduceAnimations || settings.batterySaverMode || isLowBattery
    val video = state.currentVideo
    val baseTop = Color(video?.gradientEndHex ?: 0xFF3E2978)
    val baseBottom = Color(video?.gradientStartHex ?: 0xFFE88D67)
    var sampledTop by remember(video?.id) { mutableStateOf(baseTop) }
    var sampledBottom by remember(video?.id) { mutableStateOf(baseBottom) }

    // Sample live video frame colors so ambient glow & beat aura breathe with the scene
    LaunchedEffect(
        state.isPlaying,
        settings.ambientGlow,
        settings.batterySaverMode,
        state.audioConfig.audioOnlyMode,
        video?.id
    ) {
        if (!state.isPlaying || !settings.ambientGlow || settings.batterySaverMode || state.audioConfig.audioOnlyMode) {
            return@LaunchedEffect
        }
        while (true) {
            val tv = textureViewRef
            if (tv != null && tv.isAvailable) {
                val frameBmp = runCatching { tv.getBitmap(16, 16) }.getOrNull()
                if (frameBmp != null) {
                    sampleFrameAmbientColors(frameBmp)?.let { (topC, botC) ->
                        sampledTop = topC
                        sampledBottom = botC
                    }
                    if (!frameBmp.isRecycled) frameBmp.recycle()
                }
            }
            delay(480L)
        }
    }

    val ambientTop by animateColorAsState(
        targetValue = sampledTop,
        animationSpec = tween(720),
        label = "live_ambient_top"
    )
    val ambientBottom by animateColorAsState(
        targetValue = sampledBottom,
        animationSpec = tween(720),
        label = "live_ambient_bottom"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (settings.ambientGlow && !settings.batterySaverMode) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF17123A),
                            ambientTop.copy(alpha = 0.78f),
                            ambientBottom.copy(alpha = 0.85f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(Color.Black, Color(0xFF0E0C1D)))
                }
            )
    ) {
        // Music & beat-reactive radial ambient aura behind player
        if (settings.ambientGlow && !settings.batterySaverMode) {
            LiveAudioAuraLayer(
                telemetryFlow = audioTelemetryFlow,
                ambientTop = ambientTop,
                ambientBottom = ambientBottom,
                isPlaying = state.isPlaying,
                reduceAnim = reduceAnim
            )
        }

        // Video Canvas (kept warm & ready even when Music Feel Stage is toggled)
        val showFeelStage = state.audioConfig.audioOnlyMode || state.audioConfig.musicFeelStage
        if (!state.audioConfig.audioOnlyMode) {
            val aspectModifier = when (state.aspectRatioMode) {
                AspectRatioMode.FIT -> Modifier.fillMaxSize()
                AspectRatioMode.FILL, AspectRatioMode.CROP -> Modifier.fillMaxSize()
                AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                AspectRatioMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                AspectRatioMode.RATIO_21_9 -> Modifier.fillMaxWidth().aspectRatio(21f / 9f)
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .then(aspectModifier)
                    .alpha(if (showFeelStage) 0f else 1f)
                    .graphicsLayer {
                        scaleX = state.zoomScale * (if (state.flippedHorizontal) -1f else 1f)
                        scaleY = state.zoomScale
                        rotationZ = state.rotationDegrees
                    }
            ) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).also { tv ->
                            textureViewRef = tv
                            exoPlayer.setVideoTextureView(tv)
                        }
                    },
                    update = { tv ->
                        textureViewRef = tv
                        val cm = buildEnhancementColorMatrix(state.videoEnhancement)
                        val paint = Paint().apply {
                            colorFilter = ColorMatrixColorFilter(cm)
                        }
                        tv.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Gesture Detector Layer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.isLocked, settings.gestureControls, state.playbackSpeed) {
                    detectTapGestures(
                        onTap = {
                            if (!state.isLocked) showControls = !showControls
                        },
                        onDoubleTap = { offset ->
                            if (state.isLocked || !settings.gestureControls) return@detectTapGestures
                            val isRight = offset.x > size.width / 2f
                            val deltaMs = settings.seekIntervalSeconds * 1000L
                            onSeekBy(if (isRight) deltaMs else -deltaMs)
                            doubleTapSideRight = isRight
                            overlayType = GestureOverlayType.DOUBLE_TAP
                            overlayText = if (isRight) "+${settings.seekIntervalSeconds}s" else "-${settings.seekIntervalSeconds}s"
                        },
                        onLongPress = {
                            if (state.isLocked || !settings.gestureControls) return@detectTapGestures
                            onSetSpeed(2.0f)
                            overlayType = GestureOverlayType.TURBO_2X
                            overlayText = "2.0x Speed"
                        },
                        onPress = {
                            val prev = state.playbackSpeed
                            tryAwaitRelease()
                            if (overlayType == GestureOverlayType.TURBO_2X) {
                                onSetSpeed(if (prev == 2.0f) 1.0f else prev)
                                overlayType = GestureOverlayType.NONE
                            }
                        }
                    )
                }
                .pointerInput(state.isLocked, settings.gestureControls) {
                    if (state.isLocked || !settings.gestureControls) return@pointerInput
                    detectDragGestures(
                        onDragEnd = {
                            if (overlayType == GestureOverlayType.TURBO_2X) {
                                onSetSpeed(1.0f)
                            }
                            overlayType = GestureOverlayType.NONE
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val x = change.position.x
                            if (kotlin.math.abs(dragAmount.x) > kotlin.math.abs(dragAmount.y) * 1.3f) {
                                // Horizontal seek
                                val deltaMs = (dragAmount.x * 120f).toLong()
                                onSeekBy(deltaMs)
                                overlayType = GestureOverlayType.SEEK
                                overlayText = formatDuration(state.currentPositionMs)
                            } else {
                                val delta = -dragAmount.y / 450f
                                if (x < size.width / 2f) {
                                    // Left: Brightness
                                    brightnessLevel = (brightnessLevel + delta).coerceIn(0.05f, 1.0f)
                                    activity?.window?.let { win ->
                                        val lp = win.attributes
                                        lp.screenBrightness = brightnessLevel
                                        win.attributes = lp
                                    }
                                    overlayType = GestureOverlayType.BRIGHTNESS
                                    overlayProgress = brightnessLevel
                                    overlayText = "${(brightnessLevel * 100).toInt()}%"
                                } else {
                                    // Right: Volume
                                    volumeLevel = (volumeLevel + delta).coerceIn(0f, 1f)
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (volumeLevel * maxVol).roundToInt(), 0)
                                    overlayType = GestureOverlayType.VOLUME
                                    overlayProgress = volumeLevel
                                    overlayText = "${(volumeLevel * 100).toInt()}%"
                                }
                            }
                        }
                    )
                }
                .pointerInput(state.isLocked) {
                    if (state.isLocked) return@pointerInput
                    detectTransformGestures { _, _, zoom, _ ->
                        if (kotlin.math.abs(zoom - 1f) > 0.02f) {
                            onSetZoom((state.zoomScale * zoom).coerceIn(0.6f, 3.0f))
                        }
                    }
                }
        ) {}

        if (showFeelStage) {
            MusicFeelStage(
                video = video,
                isPlaying = state.isPlaying,
                audioConfig = state.audioConfig,
                telemetryFlow = audioTelemetryFlow,
                ambientTop = ambientTop,
                ambientBottom = ambientBottom,
                accent = tokens.accent,
                onSelectPreset = { name, bands ->
                    onUpdateAudio { it.copy(presetName = name, bandLevelsMb = bands) }
                },
                onBackToVideo = if (!state.audioConfig.audioOnlyMode) {
                    { onUpdateAudio { it.copy(musicFeelStage = false) } }
                } else null
            )
        }

        // Subtitle Overlay
        if (state.subtitleEnabled) {
            val activePos = state.currentPositionMs - settings.subtitleStyle.syncDelayMs
            val externalText = remember(state.externalSubtitles, activePos) {
                state.externalSubtitles.firstOrNull { activePos in it.startMs..it.endMs }?.text.orEmpty()
            }
            val subText = externalText.ifBlank { state.embeddedSubtitleText }
            if (subText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = if (showControls) 168.dp else settings.subtitleStyle.bottomOffsetDp.dp,
                            start = 24.dp,
                            end = 24.dp
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = settings.subtitleStyle.bgAlpha))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = subText,
                        color = Color(settings.subtitleStyle.textColorHex),
                        fontSize = settings.subtitleStyle.fontSizeSp.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Buffering Indicator
        if (state.isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        }

        // Playback Error Overlay
        state.errorMessage?.let { err ->
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                shape = RoundedCornerShape(24.dp),
                fillColor = Color(0xD91E184A)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Stream Error",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Text(
                        text = err,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { onSwitchDecoder(state.decoderMode) }
                    ) {
                        Text("Retry", color = tokens.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Gesture Feedback Overlays (Glass Vertical Sliders & Double-Tap Burst)
        if (overlayType == GestureOverlayType.BRIGHTNESS || overlayType == GestureOverlayType.VOLUME) {
            GlassSurface(
                modifier = Modifier
                    .align(if (overlayType == GestureOverlayType.BRIGHTNESS) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(horizontal = 28.dp)
                    .size(width = 56.dp, height = 190.dp),
                shape = RoundedCornerShape(28.dp),
                fillColor = Color(0xAA17133A)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = if (overlayType == GestureOverlayType.BRIGHTNESS) Icons.Default.BrightnessHigh else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .weight(1f)
                            .padding(vertical = 8.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(overlayProgress.coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                    }
                    Text(overlayText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else if (overlayType == GestureOverlayType.DOUBLE_TAP || overlayType == GestureOverlayType.SEEK || overlayType == GestureOverlayType.TURBO_2X) {
            GlassSurface(
                modifier = Modifier
                    .align(
                        when (overlayType) {
                            GestureOverlayType.DOUBLE_TAP -> if (doubleTapSideRight) Alignment.CenterEnd else Alignment.CenterStart
                            GestureOverlayType.TURBO_2X -> Alignment.TopCenter
                            else -> Alignment.Center
                        }
                    )
                    .padding(horizontal = 36.dp, vertical = 96.dp),
                shape = RoundedCornerShape(24.dp),
                fillColor = Color(0xBB18143F)
            ) {
                Text(
                    text = overlayText,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Screen Lock Floating Button
        if (state.isLocked) {
            GlassSurface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(20.dp)
                    .clickable(onClick = onToggleLock),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Unlock screen",
                    tint = Color.White,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Top Glass Pill Bar (matching Player_2x_2b243d5a.png)
        AnimatedVisibility(
            visible = showControls && !state.isLocked,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                fillColor = Color(0x28FFFFFF),
                borderColor = Color.White.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_btn")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = video?.title ?: "Lumio Player",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // Codec/HDR Badge ("4K HDR")
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.20f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = video?.qualityBadge ?: "HD",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = {
                            onUpdateAudio { it.copy(musicFeelStage = !it.musicFeelStage) }
                        },
                        modifier = Modifier.testTag("player_feel_mode_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Music Feel Mode",
                            tint = if (state.audioConfig.musicFeelStage || state.audioConfig.audioOnlyMode) tokens.accent else Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, "Picture-in-Picture", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleRotationLock) {
                        Icon(
                            Icons.Default.ScreenRotation,
                            "Rotation Lock",
                            tint = if (state.rotationLocked) tokens.accent else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onToggleLock) {
                        Icon(Icons.Default.LockOpen, "Lock Screen", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenCastSheet, modifier = Modifier.testTag("player_top_cast_btn")) {
                        Icon(
                            imageVector = if (castState.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                            contentDescription = "Cast",
                            tint = if (castState.isCasting) tokens.accent else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Bottom Seekbar + Floating Glass Pill Control Bar (matching Player_2x_2b243d5a.png)
        AnimatedVisibility(
            visible = showControls && !state.isLocked,
            enter = fadeIn() + slideInVertically(
                animationSpec = if (reduceAnim) tween(0) else spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val totalDur = state.durationMs.coerceAtLeast(1L)
                val progress = if (isDraggingSeek) dragSeekFraction else (state.currentPositionMs.toFloat() / totalDur.toFloat()).coerceIn(0f, 1f)
                val displayPosMs = if (isDraggingSeek) (dragSeekFraction * totalDur).toLong() else state.currentPositionMs

                // Preview bubble while dragging seekbar
                if (isDraggingSeek) {
                    GlassSurface(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        fillColor = Color(0xCC17133A)
                    ) {
                        Text(
                            text = formatDuration(displayPosMs),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                if (state.audioConfig.beatVisualizerEnabled && !reduceAnim) {
                    LiveEdgeSpectrumStrip(
                        telemetryFlow = audioTelemetryFlow,
                        isPlaying = state.isPlaying,
                        ambientTop = ambientTop,
                        ambientBottom = ambientBottom,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                // Timestamps row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(displayPosMs),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = formatDuration(totalDur),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Custom glowing draggable seekbar
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .pointerInput(totalDur) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    isDraggingSeek = true
                                    dragSeekFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    onSeekTo((dragSeekFraction * totalDur).toLong())
                                    isDraggingSeek = false
                                },
                                onDragCancel = { isDraggingSeek = false },
                                onDrag = { change, _ ->
                                    change.consume()
                                    dragSeekFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                }
                            )
                        }
                        .pointerInput(totalDur) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onSeekTo((frac * totalDur).toLong())
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    val thumbSize by animateDpAsState(if (isDraggingSeek) 16.dp else 8.dp, label = "thumb_size")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.28f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                    val thumbX = (maxWidth - thumbSize) * progress
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(thumbX.roundToPx(), 0) }
                            .size(thumbSize)
                            .shadow(if (isDraggingSeek) 12.dp else 2.dp, CircleShape, spotColor = Color.White)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Floating Glass Pill Control Bar (matches Player_2x_2b243d5a.png)
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp),
                    shape = RoundedCornerShape(34.dp),
                    fillColor = Color(0x2AFFFFFF),
                    borderColor = Color.White.copy(alpha = 0.28f),
                    elevation = 16.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { onSeekBy(-(settings.seekIntervalSeconds * 1000L)) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Default.FastRewind, "Rewind", tint = Color.White, modifier = Modifier.size(22.dp))
                        }

                        val playScale by animateFloatAsState(if (state.isPlaying) 1.0f else 1.1f, label = "play_morph")
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("player_play_pause_btn")
                                .graphicsLayer { scaleX = playScale; scaleY = playScale }
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        IconButton(
                            onClick = { onSeekBy(settings.seekIntervalSeconds * 1000L) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Default.FastForward, "Forward", tint = Color.White, modifier = Modifier.size(22.dp))
                        }

                        // Dark Glass Mini Now-Playing Chip
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x9A18153A))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                .clickable { showSheet = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Brush.linearGradient(listOf(ambientBottom, ambientTop)))
                                ) {
                                    if (state.audioConfig.beatVisualizerEnabled) {
                                        LiveMiniEqualizerOverlay(
                                            telemetryFlow = audioTelemetryFlow,
                                            isPlaying = state.isPlaying
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video?.title ?: "Playing",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.25f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }

                        // Speed Chip (1.0x)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f, 0.5f, 0.75f)
                                    val next = speeds[(speeds.indexOf(state.playbackSpeed) + 1) % speeds.size]
                                    onSetSpeed(next)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${state.playbackSpeed}x",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        IconButton(onClick = onOpenCastSheet, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (castState.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                                contentDescription = "Cast",
                                tint = if (castState.isCasting) tokens.accent else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        IconButton(
                            onClick = { showSheet = true },
                            modifier = Modifier.size(34.dp).testTag("player_settings_sheet_btn")
                        ) {
                            Icon(Icons.Default.Tune, "Enhancements & EQ", tint = Color.White, modifier = Modifier.size(19.dp))
                        }

                        IconButton(
                            onClick = {
                                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val next = if (currentVol > 0) 0 else (maxVol * 0.65f).roundToInt()
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, "Mute / Volume", tint = Color.White, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }

        if (showSheet) {
            PlayerControlSheet(
                state = state,
                subtitleStyle = settings.subtitleStyle,
                onlineSubtitles = onlineSubtitles,
                onDismiss = { showSheet = false },
                onSetSpeed = onSetSpeed,
                onSetAspectRatio = onSetAspectRatio,
                onRotate90 = onRotate90,
                onFlipHorizontal = onFlipHorizontal,
                onCycleRepeat = onCycleRepeat,
                onSwitchDecoder = onSwitchDecoder,
                onSetAbA = onSetAbA,
                onSetAbB = onSetAbB,
                onClearAb = onClearAb,
                onStepFrame = onStepFrame,
                onStartSleepTimer = onStartSleepTimer,
                onCaptureSnapshot = { onCaptureSnapshot(textureViewRef?.bitmap) },
                onUpdateAudio = onUpdateAudio,
                onUpdateVideoEnhance = onUpdateVideoEnhance,
                onToggleSubtitles = onToggleSubtitles,
                onImportSubtitleUri = onImportSubtitleUri,
                onSearchOnlineSubtitles = onSearchOnlineSubtitles,
                onUpdateSubtitleStyle = onUpdateSubtitleStyle,
                onSelectTrack = onSelectTrack
            )
        }
    }
}

private fun buildEnhancementColorMatrix(enhance: VideoEnhancementConfig): ColorMatrix {
    val cm = ColorMatrix()
    // Contrast & Brightness
    val c = enhance.contrast
    val b = enhance.brightness * 255f + (1f - c) * 128f
    cm.postConcat(
        ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, b,
                0f, c, 0f, 0f, b,
                0f, 0f, c, 0f, b,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    // Saturation
    val sat = ColorMatrix().apply { setSaturation(enhance.saturation) }
    cm.postConcat(sat)

    // Night / Eye-Care warm blue-light reduction
    if (enhance.nightEyeCareFilter) {
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1.06f, 0f, 0f, 0f, 8f,
                    0f, 0.96f, 0f, 0f, 0f,
                    0f, 0f, 0.78f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return cm
}
