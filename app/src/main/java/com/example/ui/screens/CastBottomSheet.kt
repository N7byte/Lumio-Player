package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CastDeviceItem
import com.example.data.model.VideoItem
import com.example.media.CastSessionState
import com.example.ui.components.GlassSurface
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun CastBottomSheetOverlay(
    castState: CastSessionState,
    currentVideo: VideoItem?,
    onStartScan: () -> Unit,
    onEnablePreviewDevices: () -> Unit,
    onSelectDevice: (CastDeviceItem) -> Unit,
    onToggleRemotePlayPause: () -> Unit,
    onSeekRemote: (Long) -> Unit,
    onSetRemoteVolume: (Float) -> Unit,
    onToggleRemoteSubtitles: () -> Unit,
    onDisconnectCast: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    val pulseAnim = rememberInfiniteTransition(label = "cast_scan_pulse")
    val scanAlpha by pulseAnim.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "scan_alpha"
    )

    LaunchedEffect(Unit) {
        onStartScan()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD91A1645))
            .clickable(onClick = onDismiss)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top dimmed video preview matching Cast_2x_bed77607.png
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .height(180.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1B163C),
                                Color(currentVideo?.gradientEndHex ?: 0xFF6A3F7F),
                                Color(currentVideo?.gradientStartHex ?: 0xFFE88D67)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
            ) {
                if (castState.isCasting && castState.connectedDevice != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.CastConnected,
                            contentDescription = "Casting active",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Casting to ${castState.connectedDevice.name}",
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = currentVideo?.title ?: "Lumio Media",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // Frosted Glass Cast Sheet matching screenshot
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {}),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                fillColor = Color(0xE6221C52),
                borderColor = Color.White.copy(alpha = 0.18f),
                elevation = 24.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    // Drag handle pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 48.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cast to",
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = Color.White
                            )
                            Text(
                                text = castState.statusMessage,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.alpha(if (castState.isScanning) scanAlpha else 1f)
                            )
                        }
                        IconButton(onClick = onStartScan) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Rescan devices",
                                tint = Color.White
                            )
                        }
                    }

                    // If casting, display remote control panel inside the sheet
                    if (castState.isCasting && castState.connectedDevice != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            fillColor = Color.White.copy(alpha = 0.10f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Remote Controller",
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        fontSize = 14.sp
                                    )
                                    TextButton(onClick = onDisconnectCast) {
                                        Text("Resume on Phone", color = tokens.accent, fontSize = 12.sp)
                                    }
                                }
                                val dur = castState.remoteDurationMs.coerceAtLeast(1L)
                                Slider(
                                    value = (castState.remotePositionMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { frac -> onSeekRemote((frac * dur).toLong()) },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = tokens.accent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatDuration(castState.remotePositionMs),
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.75f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = onToggleRemoteSubtitles) {
                                            Icon(
                                                imageVector = Icons.Default.ClosedCaption,
                                                contentDescription = "Subtitles",
                                                tint = if (castState.remoteSubtitleEnabled) tokens.accent else Color.White.copy(alpha = 0.5f)
                                            )
                                        }
                                        IconButton(onClick = onToggleRemotePlayPause) {
                                            Icon(
                                                imageVector = if (castState.remotePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Remote Play/Pause",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.VolumeUp,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Slider(
                                            value = castState.remoteVolume,
                                            onValueChange = onSetRemoteVolume,
                                            modifier = Modifier.width(90.dp),
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color.White,
                                                activeTrackColor = Color.White
                                            )
                                        )
                                    }
                                    Text(
                                        text = formatDuration(dur),
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(castState.devices, key = { it.id }) { device ->
                            CastDeviceRow(
                                device = device,
                                onClick = { onSelectDevice(device) }
                            )
                        }

                        if (castState.devices.size <= 1) {
                            item {
                                TextButton(
                                    onClick = onEnablePreviewDevices,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No TV on LAN? Load Virtual Cast Receivers (Preview)",
                                        color = tokens.accent,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cancel Glass Pill Button
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("cast_cancel_btn")
                            .clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(27.dp),
                        fillColor = Color.White.copy(alpha = 0.08f)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancel",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun CastDeviceRow(
    device: CastDeviceItem,
    onClick: () -> Unit
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cast_device_${device.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        fillColor = if (device.isConnected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.09f),
        borderColor = if (device.isConnected) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.14f),
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (device.isConnected) Icons.Default.CastConnected else Icons.Default.Cast,
                contentDescription = device.protocol.label,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Color.White
                )
                val status = if (device.isLocalPhone) {
                    "Local playback"
                } else if (device.isConnected) {
                    "${device.protocol.label} · Connected"
                } else {
                    "${device.protocol.label} · Ready"
                }
                Text(
                    text = status,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}
