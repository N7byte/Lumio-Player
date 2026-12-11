package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlaylistWithCount
import com.example.data.model.SortField
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import com.example.ui.components.GlassSurface
import com.example.ui.components.VideoThumbnailBox
import com.example.ui.components.formatDuration
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FoldersAndLibraryScreen(
    videos: List<VideoItem>,
    vaultVideos: List<VideoItem>,
    folders: List<VideoFolder>,
    playlists: List<PlaylistWithCount>,
    sortField: SortField,
    sortAscending: Boolean,
    vaultUnlocked: Boolean,
    kidsModeEnabled: Boolean,
    onSortChange: (SortField, Boolean) -> Unit,
    onPlayVideo: (VideoItem, List<VideoItem>) -> Unit,
    onImportUris: (List<Uri>) -> Unit,
    onImportFolderTree: (Uri) -> Unit,
    onRefreshScan: () -> Unit,
    onAddNetworkStream: (String, String) -> Unit,
    onRenameVideo: (String, String) -> Unit,
    onDeleteVideos: (List<String>) -> Unit,
    onMoveToVault: (List<String>, Boolean) -> Unit,
    onAddToPlaylist: (Long, List<String>) -> Unit,
    onUnlockVaultPin: (String) -> Boolean,
    onLockVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalLumioTokens.current

    var selectedFolderName by remember { mutableStateOf<String?>(null) }
    var viewingVault by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showUrlDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<VideoItem?>(null) }
    var infoTarget by remember { mutableStateOf<VideoItem?>(null) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
        onResult = onImportUris
    )
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { uri -> uri?.let(onImportFolderTree) }
    )

    val displayedVideos = remember(videos, vaultVideos, selectedFolderName, viewingVault) {
        when {
            viewingVault -> vaultVideos
            selectedFolderName != null -> videos.filter { it.folderName == selectedFolderName }
            else -> videos
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            viewingVault -> "Private Vault"
                            selectedFolderName != null -> selectedFolderName!!
                            else -> "Folders & Library"
                        },
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = tokens.textPrimary
                    )
                    if (viewingVault || selectedFolderName != null) {
                        TextButton(onClick = {
                            if (viewingVault) onLockVault()
                            viewingVault = false
                            selectedFolderName = null
                            selectedIds.clear()
                        }) {
                            Text("Back", color = tokens.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (!viewingVault) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            QuickSourceChip(Icons.Default.Refresh, "Rescan", onRefreshScan)
                        }
                        item {
                            QuickSourceChip(Icons.Default.Add, "Pick Videos") {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                        }
                        item {
                            QuickSourceChip(Icons.Default.CreateNewFolder, "Link Folder") {
                                folderPicker.launch(null)
                            }
                        }
                        item {
                            QuickSourceChip(Icons.Default.Link, "Stream URL") {
                                showUrlDialog = true
                            }
                        }
                        if (!kidsModeEnabled) {
                            item {
                                QuickSourceChip(
                                    icon = if (vaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    label = "Vault (${vaultVideos.size})"
                                ) {
                                    if (vaultUnlocked) viewingVault = true else showPinDialog = true
                                }
                            }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(visible = selectedIds.isNotEmpty()) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        fillColor = tokens.accent.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${selectedIds.size} selected", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                            Row {
                                if (selectedIds.size == 1) {
                                    val single = displayedVideos.firstOrNull { it.id == selectedIds.first() }
                                    IconButton(onClick = { renameTarget = single }) {
                                        Icon(Icons.Default.DriveFileRenameOutline, "Rename", tint = tokens.textPrimary)
                                    }
                                    IconButton(onClick = { infoTarget = single }) {
                                        Icon(Icons.Default.Info, "Details", tint = tokens.textPrimary)
                                    }
                                    IconButton(onClick = {
                                        single?.let { v ->
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, v.title)
                                                putExtra(Intent.EXTRA_TEXT, "${v.title} — ${v.uri}")
                                            }
                                            context.startActivity(Intent.createChooser(share, "Share Video"))
                                        }
                                    }) {
                                        Icon(Icons.Default.Share, "Share", tint = tokens.textPrimary)
                                    }
                                }
                                if (playlists.isNotEmpty() && !viewingVault) {
                                    IconButton(onClick = { showPlaylistPicker = true }) {
                                        Icon(Icons.Default.PlaylistAdd, "Add to playlist", tint = tokens.textPrimary)
                                    }
                                }
                                if (!kidsModeEnabled) {
                                    IconButton(onClick = {
                                        onMoveToVault(selectedIds.toList(), !viewingVault)
                                        selectedIds.clear()
                                    }) {
                                        Icon(
                                            if (viewingVault) Icons.Default.LockOpen else Icons.Default.Lock,
                                            if (viewingVault) "Restore from Vault" else "Move to Vault",
                                            tint = tokens.textPrimary
                                        )
                                    }
                                    IconButton(onClick = {
                                        onDeleteVideos(selectedIds.toList())
                                        selectedIds.clear()
                                    }) {
                                        Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFE54D66))
                                    }
                                }
                                IconButton(onClick = { selectedIds.clear() }) {
                                    Icon(Icons.Default.Close, "Clear selection", tint = tokens.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (!viewingVault && selectedFolderName == null && folders.isNotEmpty()) {
                item {
                    Text(
                        text = "FOLDERS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = tokens.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(folders, key = { it.name }) { folder ->
                            GlassSurface(
                                modifier = Modifier
                                    .width(156.dp)
                                    .testTag("folder_${folder.name}")
                                    .clickable { selectedFolderName = folder.name },
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Icon(Icons.Default.Folder, null, tint = tokens.accent, modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = folder.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("${folder.videoCount} videos", fontSize = 12.sp, color = tokens.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "VIDEOS (${displayedVideos.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = tokens.textSecondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SortField.entries) { field ->
                            val active = field == sortField
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) tokens.accent else tokens.glassFillElevated)
                                    .clickable {
                                        if (active) onSortChange(field, !sortAscending)
                                        else onSortChange(field, false)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = field.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (active) Color.White else tokens.textPrimary
                                    )
                                    if (active) {
                                        Icon(
                                            imageVector = if (sortAscending) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayedVideos.isEmpty()) {
                item {
                    GlassSurface(shape = RoundedCornerShape(24.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (viewingVault) "Vault is empty. Long-press any video to lock it here."
                                else "No device videos found yet. Tap Pick Videos or Link Folder.",
                                color = tokens.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                val rows = if (isLandscape) displayedVideos.chunked(2) else displayedVideos.map { listOf(it) }
                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowVideos ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowVideos.forEach { video ->
                            val selected = video.id in selectedIds
                            VideoListGlassRow(
                                video = video,
                                selected = selected,
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        if (selected) selectedIds.remove(video.id) else selectedIds.add(video.id)
                                    } else {
                                        onPlayVideo(video, displayedVideos)
                                    }
                                },
                                onLongClick = {
                                    if (selected) selectedIds.remove(video.id) else selectedIds.add(video.id)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isLandscape && rowVideos.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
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

    val dialogBg = if (tokens.isLight) Color(0xFFF5F3FF) else Color(0xFF231D54)

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = dialogBg,
            title = { Text("Enter Vault PIN", color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default PIN is 0000 (editable in Settings)", fontSize = 12.sp, color = tokens.textSecondary)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                pinInput = it
                                pinError = false
                            }
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = pinError,
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                    )
                    if (pinError) Text("Incorrect PIN", color = Color(0xFFE54D66), fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onUnlockVaultPin(pinInput)) {
                        showPinDialog = false
                        viewingVault = true
                    } else {
                        pinError = true
                    }
                }) { Text("Unlock", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = dialogBg,
            title = { Text("Rename Video", color = tokens.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = tokens.textPrimary, unfocusedTextColor = tokens.textPrimary)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameVideo(target.id, newName)
                    renameTarget = null
                    selectedIds.clear()
                }) { Text("Save", color = tokens.accent) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = tokens.textSecondary) }
            }
        )
    }

    infoTarget?.let { info ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = dialogBg,
            title = { Text(info.title, color = tokens.textPrimary, fontFamily = PoppinsFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolution: ${info.resolutionText} (${info.qualityBadge})", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Codec: ${info.codecLabel} · ${info.fps} fps", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Audio: ${info.audioLabel}", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Bitrate: ${info.bitrateKbps} kbps", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Duration: ${formatDuration(info.durationMs)}", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Size: ${formatFileSize(info.sizeBytes)}", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Folder: ${info.folderName}", color = tokens.textPrimary, fontSize = 13.sp)
                    Text("Source: ${info.uri}", color = tokens.textSecondary, fontSize = 11.sp, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = { infoTarget = null }) { Text("Close", color = tokens.accent) }
            }
        )
    }

    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            containerColor = dialogBg,
            title = { Text("Add to Playlist", color = tokens.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.glassFillElevated)
                                .clickable {
                                    onAddToPlaylist(pl.id, selectedIds.toList())
                                    selectedIds.clear()
                                    showPlaylistPicker = false
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pl.name, color = tokens.textPrimary, fontWeight = FontWeight.Medium)
                            Text("${pl.videoCount}", color = tokens.accent)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistPicker = false }) { Text("Done", color = tokens.textSecondary) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListGlassRow(
    video: VideoItem,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumioTokens.current
    GlassSurface(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(22.dp),
        borderColor = if (selected) tokens.accent else tokens.glassBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoThumbnailBox(
                video = video,
                modifier = Modifier
                    .size(width = 86.dp, height = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                if (video.durationMs > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(formatDuration(video.durationMs), fontSize = 10.sp, color = Color.White)
                    }
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${video.qualityBadge} · ${video.codecLabel} · ${formatFileSize(video.sizeBytes)}",
                    fontSize = 12.sp,
                    color = tokens.textSecondary
                )
                if (video.lastPositionMs > 0L) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(tokens.textMuted.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(video.progressFraction.coerceIn(0.05f, 1f))
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                    }
                }
            }
            if (selected) {
                Icon(Icons.Default.CheckCircle, "Selected", tint = tokens.accent)
            }
        }
    }
}

@Composable
private fun QuickSourceChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    GlassSurface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tokens.accent, modifier = Modifier.size(18.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
        }
    }
}
