package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class DecoderMode {
    HARDWARE,
    SOFTWARE,
    AUTO
}

@Serializable
enum class RepeatMode {
    NONE,
    ONE,
    ALL,
    SHUFFLE
}

@Serializable
enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    RATIO_21_9("21:9"),
    CROP("Crop")
}

@Serializable
enum class SortField(val label: String) {
    DATE_ADDED("Date"),
    NAME("Name"),
    DURATION("Duration"),
    SIZE("Size"),
    RESOLUTION("Resolution")
}

@Serializable
enum class LumioThemeMode(val label: String) {
    MIDNIGHT_PURPLE("Lumio Midnight"),
    AMOLED_BLACK("AMOLED Black"),
    FROSTED_LIGHT("Frosted Light")
}

@Serializable
enum class AccentPreset(val label: String, val hex: Long) {
    LUMINOUS_VIOLET("Violet", 0xFF9D8CFF),
    SUNSET_CORAL("Coral", 0xFFE88873),
    ICY_CYAN("Cyan", 0xFF5BC0EB),
    ROSE_AURORA("Rose", 0xFFD96C94),
    MINT_PRISM("Mint", 0xFF4EE3B6)
}

@Serializable
enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी"),
    SPANISH("es", "Español")
}

@Serializable
enum class BufferProfile(val label: String, val minMs: Int, val maxMs: Int) {
    LOW_LATENCY("Low Latency", 1500, 5000),
    BALANCED("Balanced", 3000, 15000),
    HIGH_4K("4K / 8K Smooth", 6000, 45000)
}

@Serializable
data class VideoItem(
    val id: String,
    val title: String,
    val uri: String,
    val folderName: String,
    val durationMs: Long,
    val lastPositionMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
    val codecLabel: String = "HEVC",
    val audioLabel: String = "5.1 audio",
    val qualityBadge: String = "4K HDR",
    val fps: Float = 60f,
    val bitrateKbps: Int = 18500,
    val isFavorite: Boolean = false,
    val isInVault: Boolean = false,
    val isNew: Boolean = true,
    val isNetworkStream: Boolean = false,
    val gradientStartHex: Long = 0xFFFF966D,
    val gradientEndHex: Long = 0xFFAB479F,
    val addedAtMs: Long = System.currentTimeMillis(),
    val lastPlayedAtMs: Long = 0L,
    val subtitleUri: String? = null
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingMs: Long
        get() = (durationMs - lastPositionMs).coerceAtLeast(0L)

    val technicalSummary: String
        get() = "$qualityBadge · $codecLabel · $audioLabel"

    val resolutionText: String
        get() = "${width}×${height}"
}

data class VideoFolder(
    val name: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val latestAddedMs: Long,
    val previewVideo: VideoItem?
)

data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val videoCount: Int,
    val previewStartHex: Long,
    val previewEndHex: Long
)

@Serializable
data class SubtitleStyleConfig(
    val fontSizeSp: Float = 18f,
    val textColorHex: Long = 0xFFFFFFFF,
    val bgAlpha: Float = 0.45f,
    val outlineEnabled: Boolean = true,
    val bottomOffsetDp: Float = 86f,
    val syncDelayMs: Long = 0L
)

@Serializable
data class AudioEqConfig(
    val presetName: String = "Flat",
    val bandLevelsMb: List<Int> = List(10) { 0 },
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val volumeBoostPercent: Int = 100,
    val audioDelayMs: Long = 0L,
    val audioOnlyMode: Boolean = false,
    val beatVisualizerEnabled: Boolean = true,
    val musicFeelStage: Boolean = false
)

@Serializable
data class VideoEnhancementConfig(
    val brightness: Float = 0f,       // -0.4 to 0.4
    val contrast: Float = 1f,         // 0.6 to 1.6
    val saturation: Float = 1f,       // 0.0 to 1.8
    val hue: Float = 0f,              // -45 to 45 deg
    val gamma: Float = 1f,            // 0.7 to 1.5
    val sharpnessEnabled: Boolean = false,
    val nightEyeCareFilter: Boolean = false,
    val upscalingShaderEnabled: Boolean = false,
    val hdrToneMappingEnabled: Boolean = true,
    val deinterlaceEnabled: Boolean = false
)

@Serializable
data class LumioSettings(
    val hardwareDecoding: Boolean = true,
    val gestureControls: Boolean = true,
    val resumePlayback: Boolean = true,
    val ambientGlow: Boolean = true,
    val introAnimationAndSound: Boolean = true,
    val reduceAnimations: Boolean = false,
    val defaultSpeed: Float = 1.0f,
    val seekIntervalSeconds: Int = 10,
    val themeMode: LumioThemeMode = LumioThemeMode.FROSTED_LIGHT,
    val accentPreset: AccentPreset = AccentPreset.LUMINOUS_VIOLET,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val bufferProfile: BufferProfile = BufferProfile.BALANCED,
    val batterySaverMode: Boolean = false,
    val kidsModeEnabled: Boolean = false,
    val proUnlocked: Boolean = false,
    val showAdsBanner: Boolean = false,
    val vaultPin: String = "0000",
    val biometricVaultEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig()
)

data class SubtitleCueItem(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

enum class CastProtocol(val label: String) {
    CHROMECAST("Chromecast"),
    GOOGLE_CAST("Google Cast"),
    DLNA("DLNA"),
    MIRACAST("Miracast"),
    LOCAL("Local playback")
}

data class CastDeviceItem(
    val id: String,
    val name: String,
    val protocol: CastProtocol,
    val host: String = "",
    val port: Int = 0,
    val signalStrength: Int = 4,
    val isConnected: Boolean = false,
    val isLocalPhone: Boolean = false
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class DownloadTaskItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val localPath: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val status: DownloadStatus
) {
    val progress: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}
