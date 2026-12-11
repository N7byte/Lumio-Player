package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.VideoItem
import com.example.ui.theme.LocalLumioTokens
import java.io.File
import java.util.Locale

@Composable
fun LumioBackdrop(
    modifier: Modifier = Modifier,
    ambientStart: Color? = null,
    ambientEnd: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLumioTokens.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ambientStart ?: tokens.bgTop,
                        tokens.bgMid,
                        ambientEnd ?: tokens.bgBottom
                    )
                )
            ),
        content = content
    )
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    fillColor: Color? = null,
    borderColor: Color? = null,
    elevation: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalLumioTokens.current
    val fill = fillColor ?: tokens.glassFill
    val border = borderColor ?: tokens.glassBorder
    val shadowTint = if (tokens.isLight) Color(0xFF5D4EE0).copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.28f)
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        fill.copy(alpha = (fill.alpha + 0.05f).coerceAtMost(0.95f)),
                        fill
                    ),
                    start = Offset.Zero,
                    end = Offset(600f, 600f)
                )
            )
            .border(width = 1.dp, color = border, shape = shape),
        content = content
    )
}

@Composable
fun VideoThumbnailBox(
    video: VideoItem,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val thumbFile = remember(video.id) {
        File(context.cacheDir, "thumbs/${video.id}.jpg")
    }
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    Color(video.gradientStartHex),
                    Color(video.gradientEndHex)
                )
            )
        )
    ) {
        if (thumbFile.exists() && thumbFile.length() > 0L) {
            AsyncImage(
                model = thumbFile,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        content()
    }
}

@Composable
fun LumioGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    reduceAnimations: Boolean = false
) {
    val tokens = LocalLumioTokens.current
    val offTrack = if (tokens.isLight) Color(0xFF17133B).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.18f)
    val trackColor by animateColorAsState(
        targetValue = if (checked) tokens.accent else offTrack,
        animationSpec = if (reduceAnimations) tween(0) else tween(220),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (reduceAnimations) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb"
    )
    Box(
        modifier = modifier
            .size(width = 50.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, tokens.glassBorder, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

enum class LumioTab(val label: String, val tag: String, val icon: ImageVector) {
    HOME("Home", "tab_home", Icons.Default.Home),
    FOLDERS("Folders", "tab_folders", Icons.Default.Folder),
    PLAYLISTS("Playlists", "tab_playlists", Icons.Default.PlaylistPlay),
    SETTINGS("Settings", "tab_settings", Icons.Default.Settings)
}

@Composable
fun LumioGlassBottomBar(
    selectedTab: LumioTab,
    onTabSelected: (LumioTab) -> Unit,
    reduceAnimations: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    val tabs = LumioTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(32.dp),
            fillColor = if (tokens.isLight) Color(0xB8FFFFFF) else Color(0x20FFFFFF),
            borderColor = tokens.glassBorder,
            elevation = 16.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val itemWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * selectedIndex,
                    animationSpec = if (reduceAnimations) tween(0) else spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_pill"
                )
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            if (tokens.isLight) tokens.accent.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.20f)
                        )
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(26.dp))
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val active = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .testTag(tab.tag)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = tokens.accent),
                                    onClick = { onTabSelected(tab) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) tokens.textPrimary else tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LumioGlassSideRail(
    selectedTab: LumioTab,
    onTabSelected: (LumioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp)
    ) {
        GlassSurface(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight(),
            shape = RoundedCornerShape(30.dp),
            fillColor = if (tokens.isLight) Color(0xB8FFFFFF) else Color(0x20FFFFFF),
            borderColor = tokens.glassBorder,
            elevation = 14.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LumioTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (active) {
                                    if (tokens.isLight) tokens.accent.copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.20f)
                                } else Color.Transparent
                            )
                            .testTag(tab.tag)
                            .clickable { onTabSelected(tab) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) tokens.accent else tokens.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (active) tokens.textPrimary else tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlassShimmerSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp)
) {
    val tokens = LocalLumioTokens.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val baseColor = if (tokens.isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
    val hiColor = if (tokens.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.20f)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(baseColor, hiColor, baseColor),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 300f, 300f)
                )
            )
    )
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Stream"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", mb)
    }
}
