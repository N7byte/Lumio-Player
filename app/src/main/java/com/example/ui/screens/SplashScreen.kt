package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.LumioCyanAccent
import com.example.ui.theme.LumioVioletAccent
import com.example.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LumioSplashScreen(
    isWarmStart: Boolean,
    introEnabled: Boolean,
    reduceAnimations: Boolean,
    onPlayIntroSound: () -> Unit,
    onFinished: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    val haptic = LocalHapticFeedback.current

    val logoScale = remember { Animatable(if (reduceAnimations) 1f else 0.44f) }
    val logoAlpha = remember { Animatable(if (reduceAnimations) 1f else 0f) }
    val logoTiltY = remember { Animatable(if (reduceAnimations) 0f else -22f) }
    val logoTiltX = remember { Animatable(if (reduceAnimations) 0f else 12f) }
    val sweepProgress = remember { Animatable(0f) }
    val shockwave1 = remember { Animatable(0f) }
    val shockwave2 = remember { Animatable(0f) }
    val glowPulse = remember { Animatable(0f) }
    val textReveal = remember { Animatable(if (reduceAnimations) 1f else 0f) }
    val subtitleReveal = remember { Animatable(if (reduceAnimations) 1f else 0f) }

    val particleMotion = rememberInfiniteTransition(label = "splash_particles")
    val orbitPhase by particleMotion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit_phase"
    )
    val wavePhase by particleMotion.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )

    LaunchedEffect(Unit) {
        if (introEnabled) {
            onPlayIntroSound()
        }
        val totalDuration = when {
            reduceAnimations -> 650L
            isWarmStart -> 900L
            else -> 2650L
        }

        if (!reduceAnimations) {
            launch {
                logoAlpha.animateTo(1f, tween(if (isWarmStart) 200 else 380))
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1.07f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
                logoScale.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
            }
            launch {
                logoTiltY.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(if (isWarmStart) 340 else 820, easing = FastOutSlowInEasing)
                )
            }
            launch {
                logoTiltX.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(if (isWarmStart) 320 else 760, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(if (isWarmStart) 100L else 260L)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                shockwave1.animateTo(1f, tween(if (isWarmStart) 450 else 1100, easing = FastOutSlowInEasing))
            }
            launch {
                delay(if (isWarmStart) 200L else 480L)
                shockwave2.animateTo(1f, tween(if (isWarmStart) 450 else 1150, easing = FastOutSlowInEasing))
            }
            launch {
                delay(if (isWarmStart) 140L else 420L)
                sweepProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(if (isWarmStart) 340 else 780, easing = LinearEasing)
                )
            }
            launch {
                delay(if (isWarmStart) 180L else 620L)
                glowPulse.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                glowPulse.animateTo(0.42f, tween(450))
            }
            launch {
                delay(if (isWarmStart) 240L else 860L)
                textReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(if (isWarmStart) 260 else 560, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(if (isWarmStart) 320L else 1180L)
                subtitleReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(if (isWarmStart) 240 else 540, easing = FastOutSlowInEasing)
                )
            }
        }
        delay(totalDuration)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(tokens.bgTop, tokens.bgMid, tokens.bgBottom)
                )
            )
            .testTag("splash_container")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        // Ambient drifting bokeh light particles across the opening stage
        if (!reduceAnimations) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val particles = 14
                for (i in 0 until particles) {
                    val angle = orbitPhase + (i * (2f * PI.toFloat() / particles))
                    val radiusFactor = 0.22f + (i % 4) * 0.11f
                    val px = cx + cos(angle) * size.minDimension * radiusFactor
                    val py = cy + sin(angle * 0.85f) * size.minDimension * radiusFactor * 1.15f
                    val pColor = if (i % 2 == 0) LumioVioletAccent else LumioCyanAccent
                    drawCircle(
                        color = pColor.copy(alpha = 0.16f * logoAlpha.value),
                        radius = (5 + (i % 3) * 4).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(230.dp),
                contentAlignment = Alignment.Center
            ) {
                // Expanding concentric sonic shockwaves & radial neon aura
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val glowAlpha = (0.24f + glowPulse.value * 0.45f).coerceIn(0f, 0.78f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LumioVioletAccent.copy(alpha = glowAlpha),
                                LumioCyanAccent.copy(alpha = glowAlpha * 0.55f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = size.minDimension * (0.45f + glowPulse.value * 0.14f)
                        ),
                        radius = size.minDimension * 0.62f,
                        center = Offset(cx, cy)
                    )

                    if (shockwave1.value in 0.01f..0.99f) {
                        val r1 = 68.dp.toPx() + shockwave1.value * 74.dp.toPx()
                        drawCircle(
                            color = LumioVioletAccent.copy(alpha = (1f - shockwave1.value) * 0.62f),
                            radius = r1,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                    if (shockwave2.value in 0.01f..0.99f) {
                        val r2 = 68.dp.toPx() + shockwave2.value * 86.dp.toPx()
                        drawCircle(
                            color = LumioCyanAccent.copy(alpha = (1f - shockwave2.value) * 0.50f),
                            radius = r2,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Custom User Logo Image with 3D tilt, spring scale & diagonal light sweep
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                            rotationY = logoTiltY.value
                            rotationX = logoTiltX.value
                            cameraDistance = 14f * density
                        }
                        .shadow(24.dp, RoundedCornerShape(34.dp), spotColor = LumioVioletAccent)
                        .clip(RoundedCornerShape(34.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(34.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_lumio_logo),
                        contentDescription = "Lumio Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sweep = sweepProgress.value
                        if (sweep in 0.01f..0.99f) {
                            val sweepX = (sweep * 2.4f - 0.7f) * size.width
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.72f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX - 40f, 0f),
                                    end = Offset(sweepX + 40f, size.height)
                                ),
                                start = Offset(sweepX - 35f, 0f),
                                end = Offset(sweepX + 35f, size.height),
                                strokeWidth = 36f
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val blurDp = ((1f - textReveal.value) * 14f).dp
            val textModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.5.dp) {
                Modifier.blur(blurDp)
            } else {
                Modifier
            }

            Text(
                text = "Lumio",
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                color = tokens.textPrimary,
                modifier = textModifier.alpha(textReveal.value)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Animated mini sonic waveform & tagline
            Row(
                modifier = Modifier.alpha(subtitleReveal.value),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 34.dp, height = 14.dp)) {
                    val bars = 5
                    val slot = size.width / bars
                    val barW = slot * 0.52f
                    for (i in 0 until bars) {
                        val amp = if (reduceAnimations) 0.55f else {
                            (0.32f + 0.68f * ((sin(wavePhase + i * 0.9f) + 1f) * 0.5f))
                        }
                        val h = size.height * amp
                        drawRoundRect(
                            color = tokens.accent,
                            topLeft = Offset(i * slot, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
                Text(
                    text = "FEEL EVERY FRAME & BEAT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp,
                    color = tokens.textSecondary
                )
            }
        }
    }
}
