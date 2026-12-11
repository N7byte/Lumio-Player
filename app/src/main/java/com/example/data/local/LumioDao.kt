package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LumioDao {
    @Query("SELECT * FROM videos WHERE isInVault = 0 ORDER BY addedAtMs DESC")
    fun observePublicVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isInVault = 1 ORDER BY addedAtMs DESC")
    fun observeVaultVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isInVault = 0 AND lastPositionMs > 0 ORDER BY lastPlayedAtMs DESC LIMIT 10")
    fun observeContinueWatching(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isInVault = 0 AND isFavorite = 1 ORDER BY addedAtMs DESC")
    fun observeFavorites(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE isInVault = 0 AND lastPlayedAtMs > 0 ORDER BY lastPlayedAtMs DESC")
    fun observeHistory(): Flow<List<VideoEntity>>

    @Query("SELECT COUNT(*) FROM videos")
    suspend fun getTotalVideoCount(): Int

    @Query("SELECT * FROM videos WHERE id = :id LIMIT 1")
    suspend fun getVideoById(id: String): VideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideo(video: VideoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<VideoEntity>)

    @Query("UPDATE videos SET lastPositionMs = :positionMs, lastPlayedAtMs = :playedAtMs, isNew = 0 WHERE id = :id")
    suspend fun updatePlaybackProgress(id: String, positionMs: Long, playedAtMs: Long)

    @Query("UPDATE videos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE videos SET isInVault = :inVault WHERE id = :id")
    suspend fun setInVault(id: String, inVault: Boolean)

    @Query("UPDATE videos SET title = :newTitle WHERE id = :id")
    suspend fun renameVideo(id: String, newTitle: String)

    @Query("UPDATE videos SET subtitleUri = :subtitleUri WHERE id = :id")
    suspend fun setSubtitleUri(id: String, subtitleUri: String?)

    @Query("DELETE FROM videos WHERE id IN (:ids)")
    suspend fun deleteVideosByIds(ids: List<String>)

    @Query("SELECT * FROM playlists ORDER BY createdAtMs DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun clearPlaylistEntries(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntry(entry: PlaylistEntryEntity)

    @Query("SELECT * FROM playlist_entries")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistEntryEntity>>

    @Query(
        "SELECT v.* FROM videos v INNER JOIN playlist_entries pe ON v.id = pe.videoId " +
            "WHERE pe.playlistId = :playlistId ORDER BY pe.sortOrder ASC"
    )
    fun observePlaylistVideos(playlistId: Long): Flow<List<VideoEntity>>

    @Query("SELECT * FROM per_video_settings WHERE videoId = :videoId LIMIT 1")
    suspend fun getPerVideoSettings(videoId: String): PerVideoSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPerVideoSettings(settings: PerVideoSettingsEntity)

    @Query("SELECT * FROM download_tasks ORDER BY id DESC")
    fun observeDownloads(): Flow<List<DownloadTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(task: DownloadTaskEntity)

    @Query("DELETE FROM download_tasks WHERE id = :id")
    suspend fun deleteDownload(id: String)
}
