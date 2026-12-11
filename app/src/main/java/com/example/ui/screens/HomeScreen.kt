package com.example.ui.screens

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VideoItem
import com.example.ui.components.GlassSurface
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    videos: List<VideoItem>,
    continueWatching: List<VideoItem>,
    searchQuery: String,
    reduceAnimations: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onImportUris: (List<Uri>) -> Unit,
    onImportFolderTree: (Uri) -> Unit,
    onRefreshScan: () -> Unit,
    onAddNetworkStream: (String, String) -> Unit,
    onOpenFolders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    var showSearchBar by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
        onResult = { uris -> onImportUris(uris) }
    )
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri -> uri?.let(onImportFolderTree) }
    )

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { videos.size.coerceAtLeast(1) }
    )

    val floatAnim = rememberInfiniteTransition(label = "carousel_idle")
    val idleOffset by floatAnim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_bob"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            // Dedicated Adaptive Landscape UI: Left Carousel + Right Continue Watching & Quick Fetch
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HomeHeaderRow(
                        showSearchBar = showSearchBar,
                        onPickVideos = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        onRefreshScan = onRefreshScan,
                        onOpenUrl = { showUrlDialog = true },
                        onToggleSearch = { showSearchBar = !showSearchBar }
                    )

                    AnimatedVisibility(visible = showSearchBar) {
                        HomeSearchInput(searchQuery, onSearchQueryChange)
                    }

                    if (videos.isEmpty()) {
                        EmptyDeviceLibraryCard(
                            onPickVideos = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onLinkFolder = { folderPicker.launch(null) },
                            onRefreshScan = onRefreshScan,
                            onOpenUrl = { showUrlDialog = true }
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 54.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("home_carousel")
                        ) { page ->
                            val video = videos[page]
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1.5f)
                            val scale = 1f - (absOffset * 0.14f).coerceAtMost(0.16f)
                            val cardAlpha = 1f - (absOffset * 0.28f).coerceAtMost(0.35f)
                            val tiltY = (pageOffset * 14f).coerceIn(-18f, 18f)
                            val floatY = if (!reduceAnimations && absOffset < 0.15f) idleOffset else 0f

                            CarouselPosterCard(
                                video = video,
                                isFocused = absOffset < 0.25f,
                                onPlay = { onPlayVideo(video) },
                                onToggleFavorite = { onToggleFavorite(video.id) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = cardAlpha
                                        if (!reduceAnimations) {
                                            rotationY = tiltY
                                            cameraDistance = 12f * density
                                            translationY = floatY
                                        }
                                    }
                            )
                        }
                        val activeVideo = videos.getOrNull(pagerState.currentPage)
                        if (activeVideo != null) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = activeVideo.title,
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeVideo.technicalSummary,
                                    fontSize = 12.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }

                // Right Column in Landscape: Continue watching + Quick Actions
                LazyColumn(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Continue watching",
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = tokens.textPrimary
                            )
                            TextButton(onClick = onOpenFolders) {
                                Text("All videos", color = tokens.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    val cwList = if (continueWatching.isNotEmpty()) continueWatching else videos
                    if (cwList.isEmpty()) {
                        item {
                            GlassSurface(shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(18.dp)) {
                                    Text(
                                        text = "No device videos loaded yet",
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Use Pick Videos or Link Folder on the left to load videos from your phone.",
                                        fontSize = 12.sp,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(cwList, key = { it.id }) { item ->
                            ContinueWatchingGlassCard(
                                video = item,
                                onClick = { onPlayVideo(item) }
                            )
                        }
                    }
                }
            }
        } else {
            // Portrait UI
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp)
            ) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
                        HomeHeaderRow(
                            showSearchBar = showSearchBar,
                            onPickVideos = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onRefreshScan = onRefreshScan,
                            onOpenUrl = { showUrlDialog = true },
                            onToggleSearch = { showSearchBar = !showSearchBar }
                        )
                    }
                }

                item {
                    AnimatedVisibility(visible = showSearchBar) {
                        Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) {
                            HomeSearchInput(searchQuery, onSearchQueryChange)
                        }
                    }
                }

                if (videos.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                            EmptyDeviceLibraryCard(
                                onPickVideos = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                onLinkFolder = { folderPicker.launch(null) },
                                onRefreshScan = onRefreshScan,
                                onOpenUrl = { showUrlDialog = true }
                            )
                        }
                    }
                } else {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 72.dp),
                            pageSpacing = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(292.dp)
                                .testTag("home_carousel")
                        ) { page ->
                            val video = videos[page]
                            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1.5f)
                            val scale = 1f - (absOffset * 0.14f).coerceAtMost(0.16f)
                            val cardAlpha = 1f - (absOffset * 0.28f).coerceAtMost(0.35f)
                            val tiltY = (pageOffset * 14f).coerceIn(-18f, 18f)
                            val blurAmount = if (!reduceAnimations && absOffset > 0.35f) ((absOffset - 0.35f) * 4f).dp else 0.dp
                            val floatY = if (!reduceAnimations && absOffset < 0.15f) idleOffset else 0f

                            val cardModifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = cardAlpha
                                    if (!reduceAnimations) {
                                        rotationY = tiltY
                                        cameraDistance = 12f * density
                                        translationY = floatY
                                    }
                                }
                                .let { mod ->
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurAmount > 0.5.dp) {
                                        mod.blur(blurAmount)
                                    } else {
                                        mod
                                    }
                                }

                            CarouselPosterCard(
                                video = video,
                                isFocused = absOffset < 0.25f,
                                onPlay = { onPlayVideo(video) },
                                onToggleFavorite = { onToggleFavorite(video.id) },
                                modifier = cardModifier
                            )
                        }

                        val activeVideo = videos.getOrNull(pagerState.currentPage)
                        if (activeVideo != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = activeVideo.title,
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 21.sp,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = activeVideo.technicalSummary,
                                    fontSize = 13.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(22.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Continue watching",
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                color = tokens.textPrimary
                            )
                            TextButton(onClick = onOpenFolders) {
                                Text(
                                    text = "All videos",
                                    color = tokens.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val cwList = if (continueWatching.isNotEmpty()) continueWatching else videos.take(4)
                    items(cwList, key = { it.id }) { item ->
                        ContinueWatchingGlassCard(
                            video = item,
                            onClick = { onPlayVideo(item) },
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }

    if (showUrlDialog) {
        AddStreamUrlDialog(
            onDismiss = { showUrlDialog = false },
            onConfirm = { title, url ->
                showUrlDialog = false
                onAddNetworkStream(title, url)
            }
        )
    }
}

@Composable
private fun HomeHeaderRow(
    showSearchBar: Boolean,
    onPickVideos: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenUrl: () -> Unit,
    onToggleSearch: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_lumio_logo),
                contentDescription = "Lumio Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Text(
                text = "Lumio",
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = tokens.textPrimary
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassSurface(
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_refresh_btn")
                    .clickable(onClick = onRefreshScan),
                shape = CircleShape,
                elevation = 6.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Refresh, "Scan device videos", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
            GlassSurface(
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_add_video_btn")
                    .clickable(onClick = onPickVideos),
                shape = CircleShape,
                elevation = 6.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, "Pick device videos", tint = tokens.textPrimary, modifier = Modifier.size(22.dp))
                }
            }
            GlassSurface(
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_add_url_btn")
                    .clickable(onClick = onOpenUrl),
                shape = CircleShape,
                elevation = 6.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, "Open stream URL", tint = tokens.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
            GlassSurface(
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_search_btn")
                    .clickable(onClick = onToggleSearch),
                shape = CircleShape,
                elevation = 6.dp
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (showSearchBar) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search videos",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSearchInput(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    val tokens = LocalLumioTokens.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search device videos, folders...", color = tokens.textMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_search_input")
        )
    }
}

@Composable
private fun EmptyDeviceLibraryCard(
    onPickVideos: () -> Unit,
    onLinkFolder: () -> Unit,
    onRefreshScan: () -> Unit,
    onOpenUrl: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_lumio_logo),
                contentDescription = "Lumio",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Fetch Your Device Videos",
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 19.sp,
                color = tokens.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pick videos from your gallery, link a device folder, or scan accessible media.",
                fontSize = 13.sp,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.accent)
                        .clickable(onClick = onPickVideos)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Pick Videos", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.glassFillElevated)
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                        .clickable(onClick = onLinkFolder)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CreateNewFolder, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                        Text("Link Folder", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onRefreshScan) {
                    Text("Rescan Device", color = tokens.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
                TextButton(onClick = onOpenUrl) {
                    Text("Open Stream URL", color = tokens.textSecondary, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CarouselPosterCard(
    video: VideoItem,
    isFocused: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    val favScale by animateFloatAsState(
        targetValue = if (video.isFavorite) 1.15f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "fav_burst"
    )

    GlassSurface(
        modifier = modifier
            .testTag("carousel_card_${video.id}")
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(28.dp),
        fillColor = if (isFocused) tokens.glassFillElevated else tokens.glassFill,
        borderColor = tokens.glassBorder,
        elevation = if (isFocused) 18.dp else 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VideoThumbnailBox(
                video = video,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (video.isNew) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("NEW", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = favScale
                                scaleY = favScale
                            }
                    ) {
                        Icon(
                            imageVector = if (video.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (video.isFavorite) Color(0xFFFF6E8B) else Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isFocused) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play ${video.title}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                if (video.durationMs > 0L) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.50f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationMs),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = video.title,
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ContinueWatchingGlassCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("continue_card_${video.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnailBox(
                video = video,
                modifier = Modifier
                    .size(width = 86.dp, height = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val leftText = if (video.remainingMs > 0L && video.lastPositionMs > 0L) {
                    "${formatDuration(video.remainingMs)} left"
                } else {
                    "${video.qualityBadge} · ${formatDuration(video.durationMs)}"
                }
                Text(
                    text = leftText,
                    fontSize = 13.sp,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tokens.textMuted.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(video.progressFraction.coerceIn(0.06f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(tokens.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun AddStreamUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String) -> Unit
) {
    val tokens = LocalLumioTokens.current
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isLight) Color(0xFFF5F3FF) else Color(0xFF231D54),
        titleContentColor = tokens.textPrimary,
        textContentColor = tokens.textPrimary,
        title = { Text("Open Network Stream", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Supports HTTP/HTTPS, HLS (.m3u8), DASH (.mpd), RTSP, RTMP, SMB/WebDAV links.",
                    fontSize = 12.sp,
                    color = tokens.textSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        focusedBorderColor = tokens.accent,
                        unfocusedBorderColor = tokens.textMuted
                    )
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Stream URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        focusedBorderColor = tokens.accent,
                        unfocusedBorderColor = tokens.textMuted
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { if (url.length > 7) onConfirm(title, url) }) {
                Text("Play Stream", color = tokens.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = tokens.textSecondary)
            }
        }
    )
}
