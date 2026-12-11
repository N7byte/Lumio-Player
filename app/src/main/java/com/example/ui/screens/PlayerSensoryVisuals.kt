package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AudioEqConfig
import com.example.data.model.VideoItem
import com.example.media.AudioTelemetry
import com.example.media.LumioAudioFxEngine
import com.example.ui.components.GlassSurface
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiveAudioAuraLayer(
    telemetryFlow: StateFlow<AudioTelemetry>,
    ambientTop: Color,
    ambientBottom: Color,
    isPlaying: Boolean,
    reduceAnim: Boolean,
    modifier: Modifier = Modifier
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    val pulseTransition = rememberInfiniteTransition(label = "ambient_idle_breath")
    val idleBreath by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "idle_breath"
    )

    val bassScale by animateFloatAsState(
        targetValue = if (reduceAnim) 1f else if (isPlaying) {
            idleBreath + telemetry.bassEnergy * 0.22f + telemetry.beatPulse * 0.14f
        } else idleBreath,
        animationSpec = tween(90),
        label = "bass_aura_scale"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = size.minDimension * 0.44f * bassScale
        val beatGlow = if (isPlaying) (0.18f + telemetry.overallEnergy * 0.28f + telemetry.beatPulse * 0.24f).coerceIn(0.15f, 0.72f) else 0.20f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ambientBottom.copy(alpha = beatGlow),
                    ambientTop.copy(alpha = beatGlow * 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseR.coerceAtLeast(10f)
            ),
            radius = baseR,
            center = Offset(cx, cy)
        )

        // Subtle rhythmic edge glow along left and right edges on strong beats
        if (isPlaying && !reduceAnim && (telemetry.beatPulse > 0.08f || telemetry.bassEnergy > 0.15f)) {
            val sideAlpha = (telemetry.beatPulse * 0.34f + telemetry.bassEnergy * 0.16f).coerceIn(0f, 0.48f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(ambientBottom.copy(alpha = sideAlpha), Color.Transparent),
                    startX = 0f,
                    endX = size.width * 0.20f
                ),
                size = Size(size.width * 0.20f, size.height)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, ambientTop.copy(alpha = sideAlpha)),
                    startX = size.width * 0.80f,
                    endX = size.width
                ),
                topLeft = Offset(size.width * 0.80f, 0f),
                size = Size(size.width * 0.20f, size.height)
            )
        }
    }
}

@Composable
fun MusicFeelStage(
    video: VideoItem?,
    isPlaying: Boolean,
    audioConfig: AudioEqConfig,
    telemetryFlow: StateFlow<AudioTelemetry>,
    ambientTop: Color,
    ambientBottom: Color,
    accent: Color,
    onSelectPreset: (String, List<Int>) -> Unit,
    onBackToVideo: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    val discSpin = rememberInfiniteTransition(label = "vinyl_spin")
    val spinDeg by discSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "disc_angle"
    )
    val beatScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f + telemetry.bassEnergy * 0.07f + telemetry.beatPulse * 0.06f else 0.98f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "disc_beat_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 72.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth > maxHeight
        val discSize = if (isWide) 172.dp else 210.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)
            ) {
                RadialDiscSpectrum(
                    video = video,
                    discSize = discSize,
                    spinDeg = if (isPlaying) spinDeg else 0f,
                    beatScale = beatScale,
                    telemetry = telemetry,
                    ambientTop = ambientTop,
                    ambientBottom = ambientBottom,
                    accent = accent
                )
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MusicStageDetailsAndPresets(
                        video = video,
                        audioConfig = audioConfig,
                        telemetry = telemetry,
                        accent = accent,
                        onSelectPreset = { name, bands ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectPreset(name, bands)
                        },
                        onBackToVideo = onBackToVideo,
                        alignStart = true
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                RadialDiscSpectrum(
                    video = video,
                    discSize = discSize,
                    spinDeg = if (isPlaying) spinDeg else 0f,
                    beatScale = beatScale,
                    telemetry = telemetry,
                    ambientTop = ambientTop,
                    ambientBottom = ambientBottom,
                    accent = accent
                )
                MusicStageDetailsAndPresets(
                    video = video,
                    audioConfig = audioConfig,
                    telemetry = telemetry,
                    accent = accent,
                    onSelectPreset = { name, bands ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectPreset(name, bands)
                    },
                    onBackToVideo = onBackToVideo,
                    alignStart = false
                )
            }
        }
    }
}

@Composable
private fun RadialDiscSpectrum(
    video: VideoItem?,
    discSize: androidx.compose.ui.unit.Dp,
    spinDeg: Float,
    beatScale: Float,
    telemetry: AudioTelemetry,
    ambientTop: Color,
    ambientBottom: Color,
    accent: Color
) {
    Box(
        modifier = Modifier.size(discSize + 76.dp),
        contentAlignment = Alignment.Center
    ) {
        // 36-bar circular audio spectrum visualizer around the vinyl/artwork disc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val innerR = (discSize.toPx() / 2f) + 12.dp.toPx()
            val maxBar = 28.dp.toPx()
            val barCount = 36

            // Outer beat pulse halo ring
            drawCircle(
                color = accent.copy(alpha = (0.14f + telemetry.beatPulse * 0.35f).coerceIn(0f, 0.5f)),
                radius = innerR + telemetry.bassEnergy * 18.dp.toPx(),
                center = Offset(cx, cy)
            )

            for (i in 0 until barCount) {
                val band = telemetry.bands[i % telemetry.bands.size]
                val mirrorBand = telemetry.bands[(telemetry.bands.size - 1 - (i % telemetry.bands.size))]
                val level = ((band + mirrorBand) * 0.5f + telemetry.beatPulse * 0.18f).coerceIn(0.06f, 1f)
                val angleRad = (i.toFloat() / barCount) * (2.0 * PI) - PI / 2.0
                val startX = cx + cos(angleRad).toFloat() * innerR
                val startY = cy + sin(angleRad).toFloat() * innerR
                val len = 4.dp.toPx() + level * maxBar
                val endX = cx + cos(angleRad).toFloat() * (innerR + len)
                val endY = cy + sin(angleRad).toFloat() * (innerR + len)
                val t = i.toFloat() / barCount
                val barColor = if (t < 0.5f) {
                    Color(ColorUtils.blendARGB(ambientBottom.toArgb(), accent.toArgb(), t * 2f))
                } else {
                    Color(ColorUtils.blendARGB(accent.toArgb(), ambientTop.toArgb(), (t - 0.5f) * 2f))
                }
                drawLine(
                    color = barColor.copy(alpha = 0.88f),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Rotating artwork disc with frosted glass vinyl ring
        Box(
            modifier = Modifier
                .size(discSize)
                .graphicsLayer {
                    scaleX = beatScale
                    scaleY = beatScale
                    rotationZ = spinDeg
                }
                .shadow(22.dp, CircleShape, spotColor = accent)
                .clip(CircleShape)
                .border(2.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
        ) {
            if (video != null) {
                VideoThumbnailBox(video = video, modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(ambientBottom, ambientTop)))
                )
            }
            // Frosted vinyl concentric overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))
                        )
                    )
            )
            // Center glass hub
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xBB19143C))
                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MusicStageDetailsAndPresets(
    video: VideoItem?,
    audioConfig: AudioEqConfig,
    telemetry: AudioTelemetry,
    accent: Color,
    onSelectPreset: (String, List<Int>) -> Unit,
    onBackToVideo: (() -> Unit)?,
    alignStart: Boolean
) {
    val alignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.GraphicEq, null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = if (audioConfig.audioOnlyMode) "AUDIO-ONLY FEEL MODE" else "IMMERSIVE SOUND STAGE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
                color = accent
            )
        }

        Text(
            text = video?.title ?: "Now Playing",
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center
        )

        // Live Bass / Vocal / Air meters
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TelemetryMeterPill("BASS", telemetry.bassEnergy, Color(0xFFFF7A90))
            TelemetryMeterPill("VOCAL", telemetry.midEnergy, Color(0xFF9D8CFF))
            TelemetryMeterPill("AIR", telemetry.trebleEnergy, Color(0xFF5BC0EB))
        }

        // Quick 1-tap Feel Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (alignStart) Alignment.Start else Alignment.CenterHorizontally)
        ) {
            LumioAudioFxEngine.presets.forEach { (name, bands) ->
                val selected = audioConfig.presetName == name
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) accent else Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = if (selected) 0.5f else 0.18f), RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(name, bands) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = name,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        if (onBackToVideo != null && !audioConfig.audioOnlyMode) {
            GlassSurface(
                modifier = Modifier.clickable(onClick = onBackToVideo),
                shape = RoundedCornerShape(16.dp),
                fillColor = Color.White.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Videocam, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Switch to Video Canvas", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TelemetryMeterPill(label: String, level: Float, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(62.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(level.coerceIn(0.08f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LiveEdgeSpectrumStrip(
    telemetryFlow: StateFlow<AudioTelemetry>,
    isPlaying: Boolean,
    ambientTop: Color,
    ambientBottom: Color,
    modifier: Modifier = Modifier
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    Canvas(modifier = modifier.height(22.dp)) {
        val barCount = 28
        val slotW = size.width / barCount
        val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
        for (i in 0 until barCount) {
            val mirroredIdx = if (i < barCount / 2) i else (barCount - 1 - i)
            val band = telemetry.bands[mirroredIdx % telemetry.bands.size]
            val hFrac = if (isPlaying) (0.14f + band * 0.86f).coerceIn(0.10f, 1f) else 0.12f
            val h = size.height * hFrac
            val x = i * slotW + (slotW - barW) / 2f
            val y = (size.height - h) / 2f
            val t = i.toFloat() / barCount
            val barColor = Color(ColorUtils.blendARGB(ambientBottom.toArgb(), ambientTop.toArgb(), t))
            drawRoundRect(
                color = barColor.copy(alpha = if (isPlaying) 0.82f else 0.35f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun LiveMiniEqualizerOverlay(
    telemetryFlow: StateFlow<AudioTelemetry>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    Canvas(modifier = modifier.fillMaxSize().padding(6.dp)) {
        val bars = 4
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
        for (i in 0 until bars) {
            val level = if (isPlaying) (0.22f + telemetry.bands[i * 3] * 0.78f).coerceIn(0.2f, 1f) else 0.25f
            val h = size.height * level
            val x = i * (barW + gap)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

fun sampleFrameAmbientColors(bitmap: Bitmap): Pair<Color, Color>? {
    if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
    val w = bitmap.width
    val h = bitmap.height
    var topR = 0L; var topG = 0L; var topB = 0L; var topN = 0
    var botR = 0L; var botG = 0L; var botB = 0L; var botN = 0

    for (y in 0 until h) {
        for (x in 0 until w) {
            val px = bitmap.getPixel(x, y)
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            if (y < h / 2) {
                topR += r; topG += g; topB += b; topN++
            } else {
                botR += r; botG += g; botB += b; botN++
            }
        }
    }
    if (topN == 0 || botN == 0) return null

    fun boostColor(rAvg: Long, gAvg: Long, bAvg: Long): Color {
        val rgb = android.graphics.Color.rgb(rAvg.toInt(), gAvg.toInt(), bAvg.toInt())
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(rgb, hsl)
        hsl[1] = (hsl[1] * 1.35f).coerceIn(0.28f, 0.92f)
        hsl[2] = hsl[2].coerceIn(0.22f, 0.58f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    return boostColor(topR / topN, topG / topN, topB / topN) to
        boostColor(botR / botN, botG / botN, botB / botN)
}
