package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadTaskItem
import com.example.data.model.VideoItem

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val uri: String,
    val folderName: String,
    val durationMs: Long,
    val lastPositionMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val codecLabel: String,
    val audioLabel: String,
    val qualityBadge: String,
    val fps: Float,
    val bitrateKbps: Int,
    val isFavorite: Boolean,
    val isInVault: Boolean,
    val isNew: Boolean,
    val isNetworkStream: Boolean,
    val gradientStartHex: Long,
    val gradientEndHex: Long,
    val addedAtMs: Long,
    val lastPlayedAtMs: Long,
    val subtitleUri: String?
) {
    fun toDomain() = VideoItem(
        id = id,
        title = title,
        uri = uri,
        folderName = folderName,
        durationMs = durationMs,
        lastPositionMs = lastPositionMs,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        codecLabel = codecLabel,
        audioLabel = audioLabel,
        qualityBadge = qualityBadge,
        fps = fps,
        bitrateKbps = bitrateKbps,
        isFavorite = isFavorite,
        isInVault = isInVault,
        isNew = isNew,
        isNetworkStream = isNetworkStream,
        gradientStartHex = gradientStartHex,
        gradientEndHex = gradientEndHex,
        addedAtMs = addedAtMs,
        lastPlayedAtMs = lastPlayedAtMs,
        subtitleUri = subtitleUri
    )

    companion object {
        fun fromDomain(item: VideoItem) = VideoEntity(
            id = item.id,
            title = item.title,
            uri = item.uri,
            folderName = item.folderName,
            durationMs = item.durationMs,
            lastPositionMs = item.lastPositionMs,
            sizeBytes = item.sizeBytes,
            width = item.width,
            height = item.height,
            codecLabel = item.codecLabel,
            audioLabel = item.audioLabel,
            qualityBadge = item.qualityBadge,
            fps = item.fps,
            bitrateKbps = item.bitrateKbps,
            isFavorite = item.isFavorite,
            isInVault = item.isInVault,
            isNew = item.isNew,
            isNetworkStream = item.isNetworkStream,
            gradientStartHex = item.gradientStartHex,
            gradientEndHex = item.gradientEndHex,
            addedAtMs = item.addedAtMs,
            lastPlayedAtMs = item.lastPlayedAtMs,
            subtitleUri = item.subtitleUri
        )
    }
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_entries",
    primaryKeys = ["playlistId", "videoId"]
)
data class PlaylistEntryEntity(
    val playlistId: Long,
    val videoId: String,
    val sortOrder: Int
)

@Entity(tableName = "per_video_settings")
data class PerVideoSettingsEntity(
    @PrimaryKey val videoId: String,
    val speed: Float = 1.0f,
    val zoomScale: Float = 1.0f,
    val aspectMode: String = "FIT",
    val subtitleEnabled: Boolean = true,
    val audioTrackIndex: Int = -1,
    val subtitleTrackIndex: Int = -1,
    val rotationDegrees: Float = 0f,
    val flippedHorizontal: Boolean = false
)

@Entity(tableName = "download_tasks")
data class DownloadTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUrl: String,
    val localPath: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val status: String
) {
    fun toDomain() = DownloadTaskItem(
        id = id,
        title = title,
        sourceUrl = sourceUrl,
        localPath = localPath,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.QUEUED)
    )
}
