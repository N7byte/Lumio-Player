package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadTaskItem
import com.example.data.model.PlaylistWithCount
import com.example.data.model.VideoItem
import com.example.ui.components.GlassSurface
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun PlaylistsAndToolsScreen(
    allVideos: List<VideoItem>,
    favorites: List<VideoItem>,
    history: List<VideoItem>,
    playlists: List<PlaylistWithCount>,
    downloads: List<DownloadTaskItem>,
    wifiServerUrl: String?,
    toolStatusMessage: String?,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onStartDownload: (String, String, String?) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onToggleWifiServer: () -> Unit,
    onTrimClip: (VideoItem, Long, Long, Float, Boolean) -> Unit,
    onExtractAudio: (VideoItem) -> Unit,
    onClearToolMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showDownloaderDialog by remember { mutableStateOf(false) }
    var trimTarget by remember { mutableStateOf<VideoItem?>(null) }
    var extractTarget by remember { mutableStateOf<VideoItem?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        val isLandscape = maxWidth > maxHeight
        val bottomPad = if (isLandscape) 24.dp else 114.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Playlists & Tools",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = tokens.textPrimary
                    )
                    GlassSurface(
                        modifier = Modifier
                            .testTag("create_playlist_btn")
                            .clickable { showCreatePlaylist = true },
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New playlist",
                            tint = tokens.textPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            toolStatusMessage?.let { msg ->
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        fillColor = tokens.accent.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, color = tokens.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = onClearToolMessage) {
                                Text("OK", color = tokens.accent)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "YOUR PLAYLISTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (playlists.isEmpty()) {
                    GlassSurface(shape = RoundedCornerShape(22.dp)) {
                        Box(Modifier.fillMaxWidth().padding(20.dp)) {
                            Text("Tap + to create a custom playlist", color = tokens.textSecondary, fontSize = 13.sp)
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(playlists, key = { it.id }) { pl ->
                            GlassSurface(
                                modifier = Modifier
                                    .width(180.dp)
                                    .clickable {
                                        allVideos.firstOrNull()?.let { onPlayVideo(it, allVideos) }
                                    },
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(64.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(pl.previewStartHex), Color(pl.previewEndHex))
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlaylistPlay, null, tint = Color.White, modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                pl.name,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = tokens.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text("${pl.videoCount} items", fontSize = 12.sp, color = tokens.textSecondary)
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, "Delete playlist", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { favorites.firstOrNull()?.let { onPlayVideo(it, favorites) } },
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Default.Favorite, null, tint = Color(0xFFFF6E8B))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Favorites", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                            Text("${favorites.size} videos", fontSize = 12.sp, color = tokens.textSecondary)
                        }
                    }
                    GlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { history.firstOrNull()?.let { onPlayVideo(it, history) } },
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(Icons.Default.History, null, tint = tokens.accent)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Watch History", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                            Text("${history.size} played", fontSize = 12.sp, color = tokens.textSecondary)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "MEDIA STUDIO & TOOLS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = tokens.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlassSurface(shape = RoundedCornerShape(24.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToolActionRow(
                            icon = Icons.Default.Wifi,
                            title = "Wi-Fi Transfer",
                            subtitle = wifiServerUrl?.let { "Live at $it — open in PC browser" }
                                ?: "Stream & upload videos over local Wi-Fi",
                            badge = if (wifiServerUrl != null) "STOP" else "START",
                            onClick = onToggleWifiServer
                        )
                        ToolActionRow(
                            icon = Icons.Default.Download,
                            title = "Offline Link Downloader",
                            subtitle = "Download direct MP4/MKV links with resume",
                            badge = "NEW",
                            onClick = { showDownloaderDialog = true }
                        )
                        ToolActionRow(
                            icon = Icons.Default.ContentCut,
                            title = "Clip Cutter, Rotate & Compress",
                            subtitle = "Trim segment & export with Media3 Transformer",
                            badge = "TRIM",
                            onClick = { trimTarget = allVideos.firstOrNull() }
                        )
                        ToolActionRow(
                            icon = Icons.Default.AudioFile,
                            title = "Extract Audio Track",
                            subtitle = "Convert any video to M4A audio file",
                            badge = "AUDIO",
                            onClick = { extractTarget = allVideos.firstOrNull() }
                        )
                    }
                }
            }

            if (downloads.isNotEmpty()) {
                item {
                    Text(
                        text = "DOWNLOADS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = tokens.textSecondary
                    )
                }
                items(downloads, key = { it.id }) { task ->
                    GlassSurface(shape = RoundedCornerShape(20.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                    Text(
                                        "${task.status.name} · ${task.downloadedBytes / 1024} KB",
                                        fontSize = 12.sp,
                                        color = tokens.textSecondary
                                    )
                                }
                                Row {
                                    if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED) {
                                        IconButton(onClick = { onStartDownload(task.sourceUrl, task.title, task.id) }) {
                                            Icon(Icons.Default.PlayArrow, "Resume", tint = tokens.accent)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteDownload(task.id) }) {
                                        Icon(Icons.Default.Delete, "Remove", tint = tokens.textMuted)
                                    }
                                }
                            }
                            if (task.status == DownloadStatus.DOWNLOADING) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { task.progress },
                                    modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                    color = tokens.accent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val dialogBg = if (tokens.isLight) Color(0xFFF5F3FF) else Color(0xFF231D54)

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = dialogBg,
            title = { Text("New Playlist", color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreatePlaylist(name)
                    showCreatePlaylist = false
                }) { Text("Create", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    if (showDownloaderDialog) {
        var dlTitle by remember { mutableStateOf("") }
        var dlUrl by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showDownloaderDialog = false },
            containerColor = dialogBg,
            title = { Text("Direct Video Download", color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dlTitle,
                        onValueChange = { dlTitle = it },
                        label = { Text("File title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                    )
                    OutlinedTextField(
                        value = dlUrl,
                        onValueChange = { dlUrl = it },
                        label = { Text("Direct MP4/MKV URL") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (dlUrl.length > 8) onStartDownload(dlUrl.trim(), dlTitle.ifBlank { "Lumio Download" }, null)
                    showDownloaderDialog = false
                }) { Text("Download", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showDownloaderDialog = false }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    trimTarget?.let { video ->
        var startSec by remember { mutableStateOf("0") }
        var endSec by remember { mutableStateOf("15") }
        var compress720 by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { trimTarget = null },
            containerColor = dialogBg,
            title = { Text("Trim & Export Clip", color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Source: ${video.title} (${formatDuration(video.durationMs)})", color = tokens.textPrimary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startSec,
                            onValueChange = { if (it.all(Char::isDigit)) startSec = it },
                            label = { Text("Start (sec)") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                        )
                        OutlinedTextField(
                            value = endSec,
                            onValueChange = { if (it.all(Char::isDigit)) endSec = it },
                            label = { Text("End (sec)") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { compress720 = !compress720 }
                    ) {
                        Text(
                            text = if (compress720) "[✓] Compress output to 720p" else "[ ] Keep original resolution",
                            color = tokens.accent,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = (startSec.toLongOrNull() ?: 0L) * 1000L
                    val e = ((endSec.toLongOrNull() ?: 15L) * 1000L).coerceAtLeast(s + 1000L)
                    onTrimClip(video, s, e, 0f, compress720)
                    trimTarget = null
                }) { Text("Export MP4", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { trimTarget = null }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    extractTarget?.let {
        AlertDialog(
            onDismissRequest = { extractTarget = null },
            containerColor = dialogBg,
            title = { Text("Extract Audio", color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick a video to extract its audio track:", color = tokens.textSecondary, fontSize = 13.sp)
                    allVideos.take(4).forEach { v ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.glassFillElevated)
                                .clickable {
                                    onExtractAudio(v)
                                    extractTarget = null
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(v.title, color = tokens.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(v.audioLabel, color = tokens.accent, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { extractTarget = null }) { Text("Close", color = tokens.textSecondary) }
            }
        )
    }
}

@Composable
private fun ToolActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = tokens.textPrimary)
            Text(subtitle, fontSize = 12.sp, color = tokens.textSecondary, maxLines = 2)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(tokens.accent)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(badge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
