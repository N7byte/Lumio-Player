package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Size
import androidx.documentfile.provider.DocumentFile
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.LumioDao
import com.example.data.local.PerVideoSettingsEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistEntryEntity
import com.example.data.local.VideoEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadTaskItem
import com.example.data.model.PlaylistWithCount
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.TimeUnit

class VideoLibraryRepository(
    private val context: Context,
    private val dao: LumioDao
) {
    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val publicVideos: Flow<List<VideoItem>> = dao.observePublicVideos().map { list ->
        list.map { it.toDomain() }
    }

    val vaultVideos: Flow<List<VideoItem>> = dao.observeVaultVideos().map { list ->
        list.map { it.toDomain() }
    }

    val continueWatching: Flow<List<VideoItem>> = dao.observeContinueWatching().map { list ->
        list.map { it.toDomain() }
    }

    val favorites: Flow<List<VideoItem>> = dao.observeFavorites().map { list ->
        list.map { it.toDomain() }
    }

    val history: Flow<List<VideoItem>> = dao.observeHistory().map { list ->
        list.map { it.toDomain() }
    }

    val folders: Flow<List<VideoFolder>> = publicVideos.map { videos ->
        videos.groupBy { it.folderName }
            .map { (folderName, items) ->
                VideoFolder(
                    name = folderName,
                    videoCount = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes },
                    latestAddedMs = items.maxOfOrNull { it.addedAtMs } ?: 0L,
                    previewVideo = items.firstOrNull()
                )
            }
            .sortedByDescending { it.latestAddedMs }
    }

    val playlists: Flow<List<PlaylistWithCount>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistEntries(),
        publicVideos
    ) { playlistEntities, entries, videos ->
        val videoMap = videos.associateBy { it.id }
        playlistEntities.map { pl ->
            val plEntries = entries.filter { it.playlistId == pl.id }
            val firstVideo = plEntries.firstOrNull()?.let { videoMap[it.videoId] }
            PlaylistWithCount(
                id = pl.id,
                name = pl.name,
                videoCount = plEntries.size,
                previewStartHex = firstVideo?.gradientStartHex ?: 0xFF6A5AE0,
                previewEndHex = firstVideo?.gradientEndHex ?: 0xFFAB479F
            )
        }
    }

    val downloads: Flow<List<DownloadTaskItem>> = dao.observeDownloads().map { list ->
        list.map { it.toDomain() }
    }

    fun observePlaylistVideos(playlistId: Long): Flow<List<VideoItem>> =
        dao.observePlaylistVideos(playlistId).map { list -> list.map { it.toDomain() } }

    suspend fun syncDeviceVideos(): Int = withContext(Dispatchers.IO) {
        // 1. Remove any previously seeded demo showcase videos
        val demoIds = listOf(
            "lumio_night_drive",
            "lumio_ocean",
            "lumio_sunset",
            "lumio_city_lights",
            "lumio_mountain_trip"
        )
        dao.deleteVideosByIds(demoIds)

        var discoveredCount = 0

        // 2. Fetch accessible videos from Android MediaStore
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        mediaId
                    )
                    val itemId = "ms_$mediaId"
                    val existing = dao.getVideoById(itemId)
                    val rawName = cursor.getString(nameCol) ?: "Video $mediaId"
                    val title = rawName.substringBeforeLast('.')
                    val durationMs = cursor.getLong(durCol).coerceAtLeast(0L)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val width = cursor.getInt(widthCol).takeIf { it > 0 } ?: 1920
                    val height = cursor.getInt(heightCol).takeIf { it > 0 } ?: 1080
                    val folder = cursor.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: "Device Videos"
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val addedAtMs = cursor.getLong(dateCol) * 1000L

                    val badge = when {
                        width >= 7600 -> "8K"
                        width >= 3800 -> "4K"
                        width >= 2500 -> "2K"
                        width >= 1900 -> "1080p"
                        else -> "720p"
                    }
                    val codec = when {
                        mime.contains("hevc", true) -> "HEVC"
                        mime.contains("av01", true) -> "AV1"
                        mime.contains("vp9", true) -> "VP9"
                        mime.contains("matroska", true) -> "MKV"
                        else -> "MP4"
                    }
                    val palette = pickGradientForSeed(itemId.hashCode())
                    val item = VideoItem(
                        id = itemId,
                        title = existing?.title ?: title,
                        uri = contentUri.toString(),
                        folderName = folder,
                        durationMs = durationMs,
                        lastPositionMs = existing?.lastPositionMs ?: 0L,
                        sizeBytes = sizeBytes,
                        width = width,
                        height = height,
                        codecLabel = codec,
                        audioLabel = "Stereo",
                        qualityBadge = badge,
                        fps = 30f,
                        bitrateKbps = if (durationMs > 0) ((sizeBytes * 8) / durationMs).toInt() else 0,
                        isFavorite = existing?.isFavorite ?: false,
                        isInVault = existing?.isInVault ?: false,
                        isNew = existing?.isNew ?: true,
                        isNetworkStream = false,
                        gradientStartHex = palette.first,
                        gradientEndHex = palette.second,
                        addedAtMs = if (addedAtMs > 0L) addedAtMs else System.currentTimeMillis(),
                        lastPlayedAtMs = existing?.lastPlayedAtMs ?: 0L,
                        subtitleUri = existing?.subtitleUri
                    )
                    dao.upsertVideo(VideoEntity.fromDomain(item))
                    cacheThumbnailIfMissing(item.id, contentUri)
                    discoveredCount++
                }
            }
        }

        // 3. Scan app-owned & accessible local media directories
        val localDirs = listOfNotNull(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            context.getExternalFilesDir(null)
        )
        val videoExts = setOf("mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "ts")
        localDirs.forEach { dir ->
            dir.walkTopDown()
                .filter { it.isFile && it.extension.lowercase() in videoExts }
                .forEach { file ->
                    val uri = Uri.fromFile(file)
                    val id = "local_${uri.toString().hashCode().toUInt()}"
                    if (dao.getVideoById(id) == null) {
                        val item = inspectUriMetadata(uri, file.parentFile?.name ?: "Device Storage", file.nameWithoutExtension)
                        dao.upsertVideo(VideoEntity.fromDomain(item))
                        cacheThumbnailIfMissing(item.id, uri)
                        discoveredCount++
                    }
                }
        }

        discoveredCount
    }

    fun getThumbnailFile(videoId: String): File {
        val dir = File(context.cacheDir, "thumbs").apply { mkdirs() }
        return File(dir, "$videoId.jpg")
    }

    private fun cacheThumbnailIfMissing(videoId: String, uri: Uri) {
        val outFile = getThumbnailFile(videoId)
        if (outFile.exists() && outFile.length() > 0L) return
        runCatching {
            val bitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uri.scheme == "content") {
                runCatching { context.contentResolver.loadThumbnail(uri, Size(480, 320), null) }.getOrNull()
            } else null

            val finalBitmap = bitmap ?: run {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { retriever.release() }
                }
            }

            if (finalBitmap != null) {
                outFile.outputStream().use { fos ->
                    finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                }
            }
        }
    }

    suspend fun importLocalVideoUris(uris: List<Uri>, folderLabel: String = "Picked Videos"): List<VideoItem> =
        withContext(Dispatchers.IO) {
            val imported = mutableListOf<VideoItem>()
            for (uri in uris) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val item = inspectUriMetadata(uri, folderLabel)
                dao.upsertVideo(VideoEntity.fromDomain(item))
                cacheThumbnailIfMissing(item.id, uri)
                imported.add(item)
            }
            imported
        }

    suspend fun importFolderTree(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val docTree = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val folderName = docTree.name ?: "Linked Folder"
        val videoExtensions = setOf(
            "mp4", "mkv", "avi", "mov", "webm", "flv", "wmv", "ts", "m2ts",
            "3gp", "m4v", "vob", "ogv", "rmvb"
        )
        var count = 0
        for (child in docTree.listFiles()) {
            val name = child.name.orEmpty()
            val ext = name.substringAfterLast('.', "").lowercase()
            if (child.isFile && (child.type?.startsWith("video/") == true || ext in videoExtensions)) {
                val item = inspectUriMetadata(child.uri, folderName, overrideName = name.substringBeforeLast('.'))
                dao.upsertVideo(VideoEntity.fromDomain(item))
                cacheThumbnailIfMissing(item.id, child.uri)
                count++
            }
        }
        count
    }

    suspend fun addNetworkStream(title: String, streamUrl: String): VideoItem = withContext(Dispatchers.IO) {
        val cleanTitle = title.ifBlank {
            Uri.parse(streamUrl).lastPathSegment?.substringBeforeLast('.') ?: "Network Stream"
        }
        val palette = pickGradientForSeed(cleanTitle.hashCode())
        val protocolBadge = when {
            streamUrl.contains(".m3u8", true) -> "HLS"
            streamUrl.contains(".mpd", true) -> "DASH"
            streamUrl.startsWith("rtsp://", true) -> "RTSP"
            streamUrl.startsWith("rtmp://", true) -> "RTMP"
            streamUrl.startsWith("smb://", true) -> "SMB"
            streamUrl.startsWith("ftp://", true) -> "FTP"
            else -> "STREAM"
        }
        val item = VideoItem(
            id = "stream_${UUID.randomUUID()}",
            title = cleanTitle,
            uri = streamUrl.trim(),
            folderName = "Network Streams",
            durationMs = 0L,
            sizeBytes = 0L,
            width = 1920,
            height = 1080,
            codecLabel = protocolBadge,
            audioLabel = "Stereo",
            qualityBadge = "LIVE / NET",
            fps = 60f,
            bitrateKbps = 8000,
            isNetworkStream = true,
            gradientStartHex = palette.first,
            gradientEndHex = palette.second
        )
        dao.upsertVideo(VideoEntity.fromDomain(item))
        item
    }

    private fun inspectUriMetadata(
        uri: Uri,
        folderName: String,
        overrideName: String? = null
    ): VideoItem {
        var displayName = overrideName ?: "Local Video"
        var sizeBytes = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    displayName = cursor.getString(nameIdx)?.substringBeforeLast('.') ?: displayName
                }
                if (sizeIdx >= 0) {
                    sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 1920
        var height = 1080
        var bitrateKbps = 0
        var mimeCodec = "MP4"
        runCatching {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1920
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1080
            bitrateKbps = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            mimeCodec = when {
                mime.contains("hevc", true) -> "HEVC"
                mime.contains("av01", true) -> "AV1"
                mime.contains("vp9", true) -> "VP9"
                mime.contains("matroska", true) -> "MKV"
                else -> "H.264"
            }
        }
        runCatching { retriever.release() }

        val badge = when {
            width >= 7600 -> "8K"
            width >= 3800 -> "4K"
            width >= 2500 -> "2K"
            width >= 1900 -> "1080p"
            else -> "720p"
        }
        val palette = pickGradientForSeed(uri.toString().hashCode())
        return VideoItem(
            id = "local_${uri.toString().hashCode().toUInt()}",
            title = displayName,
            uri = uri.toString(),
            folderName = folderName,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            codecLabel = mimeCodec,
            audioLabel = "Stereo",
            qualityBadge = badge,
            fps = 30f,
            bitrateKbps = bitrateKbps,
            isNetworkStream = false,
            gradientStartHex = palette.first,
            gradientEndHex = palette.second
        )
    }

    suspend fun updatePlaybackProgress(videoId: String, positionMs: Long, durationMs: Long? = null) {
        val existing = dao.getVideoById(videoId) ?: return
        val updatedDuration = if (durationMs != null && durationMs > 0L) durationMs else existing.durationMs
        dao.upsertVideo(
            existing.copy(
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = updatedDuration,
                lastPlayedAtMs = System.currentTimeMillis(),
                isNew = false
            )
        )
    }

    suspend fun toggleFavorite(videoId: String) {
        val current = dao.getVideoById(videoId) ?: return
        dao.setFavorite(videoId, !current.isFavorite)
    }

    suspend fun moveToVault(videoIds: List<String>, inVault: Boolean) {
        for (id in videoIds) {
            dao.setInVault(id, inVault)
        }
    }

    suspend fun renameVideo(videoId: String, newTitle: String) {
        if (newTitle.isNotBlank()) {
            dao.renameVideo(videoId, newTitle.trim())
        }
    }

    suspend fun setSubtitleUri(videoId: String, subtitleUri: String?) {
        dao.setSubtitleUri(videoId, subtitleUri)
    }

    suspend fun deleteVideos(videoIds: List<String>) {
        if (videoIds.isNotEmpty()) dao.deleteVideosByIds(videoIds)
    }

    suspend fun createPlaylist(name: String, initialVideoIds: List<String> = emptyList()): Long {
        val id = dao.insertPlaylist(PlaylistEntity(name = name.trim().ifBlank { "Untitled Playlist" }))
        initialVideoIds.forEachIndexed { idx, vid ->
            dao.insertPlaylistEntry(PlaylistEntryEntity(id, vid, idx))
        }
        return id
    }

    suspend fun addVideosToPlaylist(playlistId: Long, videoIds: List<String>) {
        videoIds.forEachIndexed { idx, vid ->
            dao.insertPlaylistEntry(PlaylistEntryEntity(playlistId, vid, idx + 100))
        }
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistEntries(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun getPerVideoSettings(videoId: String): PerVideoSettingsEntity {
        return dao.getPerVideoSettings(videoId) ?: PerVideoSettingsEntity(videoId = videoId)
    }

    suspend fun savePerVideoSettings(settings: PerVideoSettingsEntity) {
        dao.upsertPerVideoSettings(settings)
    }

    suspend fun startOrResumeDownload(
        url: String,
        title: String,
        existingId: String? = null
    ): Result<VideoItem> = withContext(Dispatchers.IO) {
        val taskId = existingId ?: "dl_${UUID.randomUUID()}"
        val downloadDir = File(context.getExternalFilesDir(null), "LumioDownloads").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "video_${System.currentTimeMillis()}" }
        val targetFile = File(downloadDir, "$safeName.mp4")
        val existingBytes = if (targetFile.exists()) targetFile.length() else 0L

        dao.upsertDownload(
            DownloadTaskEntity(
                id = taskId,
                title = title.ifBlank { safeName },
                sourceUrl = url,
                localPath = targetFile.absolutePath,
                downloadedBytes = existingBytes,
                totalBytes = 0L,
                status = DownloadStatus.DOWNLOADING.name
            )
        )

        runCatching {
            val reqBuilder = Request.Builder().url(url)
            if (existingBytes > 0L) {
                reqBuilder.header("Range", "bytes=$existingBytes-")
            }
            downloadClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    error("HTTP ${response.code}")
                }
                val body = response.body ?: error("Empty download body")
                val isAppend = response.code == 206 && existingBytes > 0L
                val total = if (isAppend) existingBytes + body.contentLength() else body.contentLength()
                var downloaded = if (isAppend) existingBytes else 0L

                RandomAccessFile(targetFile, "rw").use { raf ->
                    if (isAppend) raf.seek(existingBytes) else raf.setLength(0L)
                    body.byteStream().use { input ->
                        val buffer = ByteArray(16 * 1024)
                        var lastReport = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            raf.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport > 250L) {
                                lastReport = now
                                dao.upsertDownload(
                                    DownloadTaskEntity(
                                        id = taskId,
                                        title = title.ifBlank { safeName },
                                        sourceUrl = url,
                                        localPath = targetFile.absolutePath,
                                        downloadedBytes = downloaded,
                                        totalBytes = total.coerceAtLeast(downloaded),
                                        status = DownloadStatus.DOWNLOADING.name
                                    )
                                )
                            }
                        }
                    }
                }
                dao.upsertDownload(
                    DownloadTaskEntity(
                        id = taskId,
                        title = title.ifBlank { safeName },
                        sourceUrl = url,
                        localPath = targetFile.absolutePath,
                        downloadedBytes = downloaded,
                        totalBytes = downloaded,
                        status = DownloadStatus.COMPLETED.name
                    )
                )
                val imported = inspectUriMetadata(Uri.fromFile(targetFile), "Downloads", overrideName = title.ifBlank { safeName })
                dao.upsertVideo(VideoEntity.fromDomain(imported))
                imported
            }
        }.onFailure {
            dao.upsertDownload(
                DownloadTaskEntity(
                    id = taskId,
                    title = title.ifBlank { safeName },
                    sourceUrl = url,
                    localPath = targetFile.absolutePath,
                    downloadedBytes = if (targetFile.exists()) targetFile.length() else 0L,
                    totalBytes = 0L,
                    status = DownloadStatus.PAUSED.name
                )
            )
        }
    }

    suspend fun deleteDownloadTask(id: String) {
        dao.deleteDownload(id)
    }

    suspend fun clearThumbnailsAndCache(): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        context.cacheDir.walkBottomUp().forEach { file ->
            if (file.isFile) {
                cleared += file.length()
                file.delete()
            }
        }
        cleared
    }

    private fun pickGradientForSeed(seed: Int): Pair<Long, Long> {
        val palettes = listOf(
            0xFFFF966D to 0xFFAC4CA2,
            0xFF33B1C4 to 0xFF7B4CA8,
            0xFFDFB87C to 0xFFB75D7A,
            0xFF4C8CD8 to 0xFF28466E,
            0xFFF7BC75 to 0xFFE0718D,
            0xFF6B7CFF to 0xFF3B2E8A
        )
        val idx = (seed and Int.MAX_VALUE) % palettes.size
        return palettes[idx]
    }
}
