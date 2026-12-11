package com.example.viewmodel

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LumioDatabase
import com.example.data.local.LumioPreferences
import com.example.data.local.PerVideoSettingsEntity
import com.example.data.model.AccentPreset
import com.example.data.model.AppLanguage
import com.example.data.model.AspectRatioMode
import com.example.data.model.AudioEqConfig
import com.example.data.model.BufferProfile
import com.example.data.model.CastDeviceItem
import com.example.data.model.DecoderMode
import com.example.data.model.DownloadTaskItem
import com.example.data.model.LumioSettings
import com.example.data.model.LumioThemeMode
import com.example.data.model.PlaylistWithCount
import com.example.data.model.RepeatMode
import com.example.data.model.SortField
import com.example.data.model.SubtitleCueItem
import com.example.data.model.SubtitleStyleConfig
import com.example.data.model.VideoEnhancementConfig
import com.example.data.model.VideoFolder
import com.example.data.model.VideoItem
import com.example.data.repository.OnlineSubtitleResult
import com.example.data.repository.SubtitleParser
import com.example.data.repository.VideoLibraryRepository
import com.example.media.AudioTelemetry
import com.example.media.CastSessionState
import com.example.media.LocalMediaHttpServer
import com.example.media.LumioAudioFxEngine
import com.example.media.LumioCastManager
import com.example.media.LumioPlaybackService
import com.example.media.LumioReactiveAudioProcessor
import com.example.media.LumioSoundPlayer
import com.example.media.MediaToolsManager
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class TrackOption(
    val id: String,
    val label: String,
    val selected: Boolean,
    val groupIndex: Int,
    val trackIndex: Int
)

data class PlayerUiState(
    val currentVideo: VideoItem? = null,
    val queue: List<VideoItem> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val zoomScale: Float = 1.0f,
    val rotationDegrees: Float = 0f,
    val flippedHorizontal: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val decoderMode: DecoderMode = DecoderMode.HARDWARE,
    val isLocked: Boolean = false,
    val rotationLocked: Boolean = false,
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val sleepTimerRemainingSec: Int = 0,
    val audioConfig: AudioEqConfig = AudioEqConfig(),
    val videoEnhancement: VideoEnhancementConfig = VideoEnhancementConfig(),
    val externalSubtitles: List<SubtitleCueItem> = emptyList(),
    val embeddedSubtitleText: String = "",
    val subtitleEnabled: Boolean = true,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val errorMessage: String? = null,
    val toastMessage: String? = null
)

@OptIn(UnstableApi::class)
class LumioViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val db = LumioDatabase.getInstance(context)
    private val dao = db.lumioDao()
    private val preferences = LumioPreferences(context)
    val repository = VideoLibraryRepository(context, dao)
    val audioFxEngine = LumioAudioFxEngine()
    val reactiveAudioProcessor = LumioReactiveAudioProcessor()
    val soundPlayer = LumioSoundPlayer(context)
    val toolsManager = MediaToolsManager(context)

    val httpServer = LocalMediaHttpServer(context) { uri, name ->
        repository.importLocalVideoUris(listOf(uri), folderLabel = "Wi-Fi Transfers")
    }
    val castManager = LumioCastManager(context, httpServer)

    val settings: StateFlow<LumioSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LumioSettings())

    val publicVideos: StateFlow<List<VideoItem>> = repository.publicVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultVideos: StateFlow<List<VideoItem>> = repository.vaultVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<VideoItem>> = repository.continueWatching
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<VideoItem>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<VideoItem>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<VideoFolder>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithCount>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadTaskItem>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val castState: StateFlow<CastSessionState> = castManager.state
    val audioTelemetry: StateFlow<AudioTelemetry> = reactiveAudioProcessor.telemetry

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortField = MutableStateFlow(SortField.DATE_ADDED)
    val sortField: StateFlow<SortField> = _sortField.asStateFlow()

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    val filteredVideos: StateFlow<List<VideoItem>> = combine(
        publicVideos,
        searchQuery,
        sortField,
        sortAscending
    ) { videos, query, field, asc ->
        val filtered = if (query.isBlank()) videos else videos.filter {
            it.title.contains(query, true) ||
                it.folderName.contains(query, true) ||
                it.codecLabel.contains(query, true)
        }
        val comparator = when (field) {
            SortField.DATE_ADDED -> compareBy<VideoItem> { it.addedAtMs }
            SortField.NAME -> compareBy<VideoItem> { it.title.lowercase() }
            SortField.DURATION -> compareBy<VideoItem> { it.durationMs }
            SortField.SIZE -> compareBy<VideoItem> { it.sizeBytes }
            SortField.RESOLUTION -> compareBy<VideoItem> { it.width * it.height }
        }
        if (asc) filtered.sortedWith(comparator) else filtered.sortedWith(comparator.reversed())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _wifiServerUrl = MutableStateFlow<String?>(null)
    val wifiServerUrl: StateFlow<String?> = _wifiServerUrl.asStateFlow()

    private val _onlineSubtitles = MutableStateFlow<List<OnlineSubtitleResult>>(emptyList())
    val onlineSubtitles: StateFlow<List<OnlineSubtitleResult>> = _onlineSubtitles.asStateFlow()

    private val _toolStatusMessage = MutableStateFlow<String?>(null)
    val toolStatusMessage: StateFlow<String?> = _toolStatusMessage.asStateFlow()

    private val _isLowBattery = MutableStateFlow(false)
    val isLowBattery: StateFlow<Boolean> = _isLowBattery.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private var _exoPlayer: ExoPlayer? = null
    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var tickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var lastSavedPosMs: Long = -1L

    val exoPlayer: ExoPlayer
        get() = _exoPlayer ?: createExoPlayer(settings.value.hardwareDecoding, settings.value.bufferProfile)
            .also { _exoPlayer = it }

    init {
        viewModelScope.launch {
            preferences.ensureLightDefaultMigrated()
            repository.syncDeviceVideos()
            val currentSettings = preferences.settingsFlow.first()
            _playerState.update {
                it.copy(
                    playbackSpeed = currentSettings.defaultSpeed,
                    decoderMode = if (currentSettings.hardwareDecoding) DecoderMode.HARDWARE else DecoderMode.SOFTWARE
                )
            }
            checkBatteryStatus()
        }
        viewModelScope.launch {
            publicVideos.collect { videos ->
                httpServer.updateCatalog(videos)
            }
        }
    }

    fun refreshDeviceVideos() {
        viewModelScope.launch {
            val count = repository.syncDeviceVideos()
            showToast(if (count > 0) "Synced $count device video(s)" else "Tap Pick Videos or Link Folder to add device videos")
        }
    }

    private fun checkBatteryStatus() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
        _isLowBattery.value = pct in 1..20
    }

    private fun connectMediaSessionService() {
        runCatching {
            val token = SessionToken(context, ComponentName(context, LumioPlaybackService::class.java))
            mediaControllerFuture = MediaController.Builder(context, token).buildAsync()
        }
    }

    private fun createExoPlayer(hardwareDecoding: Boolean, bufferProfile: BufferProfile): ExoPlayer {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink? {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(reactiveAudioProcessor))
                    .build()
            }
        }.apply {
            setExtensionRendererMode(
                if (hardwareDecoding) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            )
            setEnableDecoderFallback(true)
        }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(bufferProfile.minMs, bufferProfile.maxMs, 1200, 2000)
            .build()
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) LumioPlayer/1.0")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            DefaultDataSource.Factory(context, httpFactory)
        )

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                addListener(playerListener)
            }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playerState.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) {
                reactiveAudioProcessor.resetTelemetry()
                persistCurrentProgress()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _playerState.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = exoPlayer.duration.takeIf { d -> d > 0 } ?: it.durationMs
                )
            }
            if (playbackState == Player.STATE_READY) {
                audioFxEngine.attachToSession(exoPlayer.audioSessionId, _playerState.value.audioConfig)
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            updateTrackLists(tracks)
        }

        override fun onCues(cueGroup: CueGroup) {
            val text = cueGroup.cues.joinToString("\n") { it.text?.toString().orEmpty() }.trim()
            _playerState.update { it.copy(embeddedSubtitleText = text) }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (_playerState.value.decoderMode == DecoderMode.HARDWARE) {
                // Automatic software decoder fallback
                switchDecoderMode(DecoderMode.SOFTWARE)
            } else {
                _playerState.update {
                    it.copy(errorMessage = error.localizedMessage ?: "Playback failed")
                }
            }
        }
    }

    fun playVideo(video: VideoItem, queueOverride: List<VideoItem>? = null) {
        viewModelScope.launch {
            val activeQueue = queueOverride ?: publicVideos.value.ifEmpty { listOf(video) }
            val perVideo = repository.getPerVideoSettings(video.id)
            val appSettings = settings.value
            val startPos = if (appSettings.resumePlayback && video.lastPositionMs < (video.durationMs - 4000L)) {
                video.lastPositionMs
            } else {
                0L
            }

            _playerState.update {
                it.copy(
                    currentVideo = video,
                    queue = activeQueue,
                    playbackSpeed = perVideo.speed,
                    zoomScale = perVideo.zoomScale,
                    aspectRatioMode = runCatching { AspectRatioMode.valueOf(perVideo.aspectMode) }
                        .getOrDefault(AspectRatioMode.FIT),
                    rotationDegrees = perVideo.rotationDegrees,
                    flippedHorizontal = perVideo.flippedHorizontal,
                    subtitleEnabled = perVideo.subtitleEnabled,
                    abLoopStartMs = null,
                    abLoopEndMs = null,
                    errorMessage = null
                )
            }

            if (!video.subtitleUri.isNullOrBlank()) {
                val cues = SubtitleParser.loadFromUri(context, video.subtitleUri)
                _playerState.update { it.copy(externalSubtitles = cues) }
            } else {
                _playerState.update { it.copy(externalSubtitles = emptyList()) }
            }

            val player = exoPlayer
            player.setMediaItem(MediaItem.fromUri(video.uri))
            player.playbackParameters = PlaybackParameters(perVideo.speed)
            player.prepare()
            if (startPos > 0L) {
                player.seekTo(startPos)
            }
            player.playWhenReady = true
            startPositionTicker()
        }
    }

    fun playNextInQueue() {
        val st = _playerState.value
        val cur = st.currentVideo ?: return
        if (st.queue.isEmpty()) return
        val next = if (st.repeatMode == RepeatMode.SHUFFLE && st.queue.size > 1) {
            st.queue.filter { it.id != cur.id }.random()
        } else {
            val idx = st.queue.indexOfFirst { it.id == cur.id }
            st.queue.getOrNull((idx + 1) % st.queue.size)
        }
        next?.let { playVideo(it, st.queue) }
    }

    fun playPreviousInQueue() {
        val st = _playerState.value
        val cur = st.currentVideo ?: return
        if (st.queue.isEmpty()) return
        val idx = st.queue.indexOfFirst { it.id == cur.id }
        val prevIdx = if (idx <= 0) st.queue.lastIndex else idx - 1
        st.queue.getOrNull(prevIdx)?.let { playVideo(it, st.queue) }
    }

    private fun handleTrackEnded() {
        val st = _playerState.value
        when (st.repeatMode) {
            RepeatMode.ONE -> {
                exoPlayer.seekTo(0L)
                exoPlayer.play()
            }
            RepeatMode.ALL, RepeatMode.SHUFFLE -> playNextInQueue()
            RepeatMode.NONE -> {
                if (st.queue.size > 1) {
                    val idx = st.queue.indexOfFirst { it.id == st.currentVideo?.id }
                    if (idx in 0 until st.queue.lastIndex) {
                        playNextInQueue()
                    }
                }
            }
        }
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val player = _exoPlayer
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { it > 0L } ?: _playerState.value.currentVideo?.durationMs ?: 0L
                    _playerState.update { it.copy(currentPositionMs = pos, durationMs = dur) }

                    // A-B Loop enforcement
                    val loopA = _playerState.value.abLoopStartMs
                    val loopB = _playerState.value.abLoopEndMs
                    if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                        player.seekTo(loopA)
                    }

                    // Periodic crash-safe resume save every 3 seconds
                    if (kotlin.math.abs(pos - lastSavedPosMs) > 3000L && player.isPlaying) {
                        lastSavedPosMs = pos
                        persistCurrentProgress()
                    }
                }
                if (castState.value.isCasting && castState.value.remotePlaying) {
                    castManager.seekRemote(castState.value.remotePositionMs + 500L)
                }
                delay(500L)
            }
        }
    }

    fun persistCurrentProgress() {
        val st = _playerState.value
        val cur = st.currentVideo ?: return
        val pos = _exoPlayer?.currentPosition ?: st.currentPositionMs
        val dur = _exoPlayer?.duration?.takeIf { it > 0 } ?: cur.durationMs
        viewModelScope.launch {
            repository.updatePlaybackProgress(cur.id, pos, dur)
        }
    }

    fun togglePlayPause() {
        if (castState.value.isCasting) {
            castManager.toggleRemotePlayPause()
            return
        }
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun pauseForNavigation() {
        persistCurrentProgress()
        if (!_playerState.value.audioConfig.audioOnlyMode) {
            _exoPlayer?.pause()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        if (castState.value.isCasting) {
            castManager.seekRemote(clamped)
        } else {
            exoPlayer.seekTo(clamped)
        }
        _playerState.update { it.copy(currentPositionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val base = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        seekTo((base + deltaMs).coerceAtLeast(0L))
    }

    fun stepFrame(forward: Boolean) {
        exoPlayer.pause()
        val frameMs = (1000f / (_playerState.value.currentVideo?.fps ?: 30f)).toLong().coerceAtLeast(16L)
        seekBy(if (forward) frameMs else -frameMs)
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _playerState.update { it.copy(playbackSpeed = clamped) }
        saveCurrentPerVideoSettings()
    }

    fun setZoom(scale: Float) {
        _playerState.update { it.copy(zoomScale = scale.coerceIn(0.5f, 3.0f)) }
        saveCurrentPerVideoSettings()
    }

    fun cycleAspectRatio() {
        val all = AspectRatioMode.entries
        val next = all[(all.indexOf(_playerState.value.aspectRatioMode) + 1) % all.size]
        setAspectRatio(next)
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _playerState.update { it.copy(aspectRatioMode = mode) }
        saveCurrentPerVideoSettings()
    }

    fun rotateVideo90() {
        _playerState.update { it.copy(rotationDegrees = (it.rotationDegrees + 90f) % 360f) }
        saveCurrentPerVideoSettings()
    }

    fun toggleFlipHorizontal() {
        _playerState.update { it.copy(flippedHorizontal = !it.flippedHorizontal) }
        saveCurrentPerVideoSettings()
    }

    fun cycleRepeatMode() {
        val all = RepeatMode.entries
        val next = all[(all.indexOf(_playerState.value.repeatMode) + 1) % all.size]
        _playerState.update { it.copy(repeatMode = next) }
    }

    fun toggleScreenLock() {
        _playerState.update { it.copy(isLocked = !it.isLocked) }
    }

    fun toggleRotationLock() {
        _playerState.update { it.copy(rotationLocked = !it.rotationLocked) }
    }

    fun setAbLoopPointA() {
        val pos = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        _playerState.update { it.copy(abLoopStartMs = pos, abLoopEndMs = null) }
    }

    fun setAbLoopPointB() {
        val pos = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        _playerState.update { it.copy(abLoopEndMs = pos) }
    }

    fun clearAbLoop() {
        _playerState.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _playerState.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _playerState.update { it.copy(sleepTimerRemainingSec = remaining) }
                delay(1000L)
                remaining--
            }
            _playerState.update { it.copy(sleepTimerRemainingSec = 0) }
            _exoPlayer?.pause()
        }
    }

    fun switchDecoderMode(mode: DecoderMode) {
        val curVideo = _playerState.value.currentVideo
        val pos = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        val wasPlaying = _exoPlayer?.isPlaying == true
        _exoPlayer?.removeListener(playerListener)
        _exoPlayer?.release()
        _exoPlayer = createExoPlayer(mode != DecoderMode.SOFTWARE, settings.value.bufferProfile)
        _playerState.update { it.copy(decoderMode = mode, errorMessage = null) }
        if (curVideo != null) {
            _exoPlayer?.setMediaItem(MediaItem.fromUri(curVideo.uri))
            _exoPlayer?.prepare()
            _exoPlayer?.seekTo(pos)
            _exoPlayer?.playWhenReady = wasPlaying
        }
    }

    fun updateAudioConfig(transform: (AudioEqConfig) -> AudioEqConfig) {
        val next = transform(_playerState.value.audioConfig)
        _playerState.update { it.copy(audioConfig = next) }
        audioFxEngine.attachToSession(exoPlayer.audioSessionId, next)
    }

    fun updateVideoEnhancement(transform: (VideoEnhancementConfig) -> VideoEnhancementConfig) {
        _playerState.update { it.copy(videoEnhancement = transform(it.videoEnhancement)) }
    }

    fun toggleSubtitleEnabled() {
        _playerState.update { it.copy(subtitleEnabled = !it.subtitleEnabled) }
        saveCurrentPerVideoSettings()
    }

    fun loadExternalSubtitleUri(uri: Uri) {
        val cur = _playerState.value.currentVideo ?: return
        viewModelScope.launch {
            val cues = SubtitleParser.loadFromUri(context, uri.toString())
            repository.setSubtitleUri(cur.id, uri.toString())
            _playerState.update { it.copy(externalSubtitles = cues, subtitleEnabled = true) }
        }
    }

    fun searchOnlineSubtitles(query: String) {
        viewModelScope.launch {
            val result = SubtitleParser.searchOpenSubtitles(query)
            result.onSuccess { list ->
                _onlineSubtitles.value = list
                if (list.isEmpty()) showToast("No subtitles found for \"$query\"")
            }.onFailure { err ->
                showToast(err.message ?: "OpenSubtitles unavailable")
            }
        }
    }

    fun selectTrack(trackType: Int, option: TrackOption) {
        val groups = exoPlayer.currentTracks.groups
        val group = groups.getOrNull(option.groupIndex) ?: return
        val paramsBuilder = exoPlayer.trackSelectionParameters.buildUpon()
        paramsBuilder.setOverrideForType(
            androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        )
        exoPlayer.trackSelectionParameters = paramsBuilder.build()
    }

    private fun updateTrackLists(tracks: Tracks) {
        val audioList = mutableListOf<TrackOption>()
        val subList = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                val fmt = group.getTrackFormat(tIdx)
                val label = fmt.label ?: fmt.language?.let { java.util.Locale.forLanguageTag(it).displayName }
                    ?: "Track ${tIdx + 1}"
                val option = TrackOption(
                    id = "${gIdx}_$tIdx",
                    label = label,
                    selected = group.isTrackSelected(tIdx),
                    groupIndex = gIdx,
                    trackIndex = tIdx
                )
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> audioList.add(option)
                    C.TRACK_TYPE_TEXT -> subList.add(option)
                }
            }
        }
        _playerState.update { it.copy(audioTracks = audioList, subtitleTracks = subList) }
    }

    private fun saveCurrentPerVideoSettings() {
        val st = _playerState.value
        val cur = st.currentVideo ?: return
        viewModelScope.launch {
            repository.savePerVideoSettings(
                PerVideoSettingsEntity(
                    videoId = cur.id,
                    speed = st.playbackSpeed,
                    zoomScale = st.zoomScale,
                    aspectMode = st.aspectRatioMode.name,
                    subtitleEnabled = st.subtitleEnabled,
                    rotationDegrees = st.rotationDegrees,
                    flippedHorizontal = st.flippedHorizontal
                )
            )
        }
    }

    // Library & Tools actions
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSort(field: SortField, ascending: Boolean) {
        _sortField.value = field
        _sortAscending.value = ascending
    }

    fun importLocalVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalVideoUris(uris)
            showToast("Added ${imported.size} video(s)")
        }
    }

    fun importFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            val count = repository.importFolderTree(treeUri)
            showToast("Scanned $count video(s) from folder")
        }
    }

    fun addNetworkStream(title: String, url: String, playNow: Boolean = true) {
        viewModelScope.launch {
            val item = repository.addNetworkStream(title, url)
            if (playNow) playVideo(item)
        }
    }

    fun toggleFavorite(videoId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(videoId)
            val cur = _playerState.value.currentVideo
            if (cur?.id == videoId) {
                _playerState.update { it.copy(currentVideo = cur.copy(isFavorite = !cur.isFavorite)) }
            }
        }
    }

    fun renameVideo(videoId: String, newTitle: String) {
        viewModelScope.launch { repository.renameVideo(videoId, newTitle) }
    }

    fun deleteVideos(ids: List<String>) {
        viewModelScope.launch { repository.deleteVideos(ids) }
    }

    fun moveToVault(ids: List<String>, inVault: Boolean) {
        viewModelScope.launch { repository.moveToVault(ids, inVault) }
    }

    fun createPlaylist(name: String, videoIds: List<String> = emptyList()) {
        viewModelScope.launch { repository.createPlaylist(name, videoIds) }
    }

    fun addVideosToPlaylist(playlistId: Long, videoIds: List<String>) {
        viewModelScope.launch { repository.addVideosToPlaylist(playlistId, videoIds) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun unlockVaultWithPin(pin: String): Boolean {
        val ok = pin == settings.value.vaultPin
        if (ok) _vaultUnlocked.value = true
        return ok
    }

    fun unlockVaultBiometric() {
        _vaultUnlocked.value = true
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun startOrResumeDownload(url: String, title: String, existingId: String? = null) {
        viewModelScope.launch {
            val res = repository.startOrResumeDownload(url, title, existingId)
            res.onSuccess { showToast("Downloaded ${it.title}") }
                .onFailure { showToast("Download paused: ${it.message}") }
        }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch { repository.deleteDownloadTask(id) }
    }

    fun toggleWifiTransferServer() {
        if (httpServer.isRunning) {
            httpServer.stop()
            _wifiServerUrl.value = null
        } else {
            httpServer.updateCatalog(publicVideos.value)
            _wifiServerUrl.value = httpServer.getServerBaseUrl()
        }
    }

    fun captureScreenshot(bitmap: Bitmap? = null) {
        val cur = _playerState.value.currentVideo ?: return
        val pos = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        viewModelScope.launch {
            toolsManager.captureScreenshot(cur, pos, bitmap)
                .onSuccess { file -> showToast("Snapshot saved: ${file.name}") }
                .onFailure { showToast("Snapshot failed: ${it.message}") }
        }
    }

    fun exportTrimmedClip(video: VideoItem, startMs: Long, endMs: Long, rotateDeg: Float = 0f, compress720p: Boolean = false) {
        viewModelScope.launch {
            _toolStatusMessage.value = "Processing clip with Media3 Transformer..."
            toolsManager.exportTrimmedClip(video, startMs, endMs, rotateDeg, false, compress720p)
                .onSuccess { file ->
                    repository.importLocalVideoUris(listOf(Uri.fromFile(file)), "Lumio Exports")
                    _toolStatusMessage.value = "Exported ${file.name}"
                }
                .onFailure { err ->
                    _toolStatusMessage.value = "Export failed: ${err.message}"
                }
        }
    }

    fun extractAudio(video: VideoItem) {
        viewModelScope.launch {
            _toolStatusMessage.value = "Extracting audio track..."
            toolsManager.extractAudioTrack(video)
                .onSuccess { file -> _toolStatusMessage.value = "Audio saved: ${file.name}" }
                .onFailure { err -> _toolStatusMessage.value = "Audio extract failed: ${err.message}" }
        }
    }

    fun clearToolMessage() { _toolStatusMessage.value = null }

    // Cast controls
    fun openCastScanner() {
        castManager.startDiscovery()
    }

    fun connectCastDevice(device: CastDeviceItem) {
        val cur = _playerState.value.currentVideo
        val pos = _exoPlayer?.currentPosition ?: _playerState.value.currentPositionMs
        castManager.connectToDevice(
            device = device,
            video = cur,
            currentPositionMs = pos,
            onTransferToRemote = { _exoPlayer?.pause() },
            onResumeOnPhone = { resumePos ->
                if (resumePos > 0L) _exoPlayer?.seekTo(resumePos)
                _exoPlayer?.play()
            }
        )
    }

    fun disconnectCast() {
        castManager.disconnect { resumePos ->
            if (resumePos > 0L) _exoPlayer?.seekTo(resumePos)
            _exoPlayer?.play()
        }
    }

    // Settings updates
    fun updateSettings(transform: (LumioSettings) -> LumioSettings) {
        viewModelScope.launch { preferences.updateSettings(transform) }
    }

    fun setSubtitleStyle(style: SubtitleStyleConfig) {
        updateSettings { it.copy(subtitleStyle = style) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val bytes = repository.clearThumbnailsAndCache()
            showToast("Cleared ${bytes / 1024} KB cache")
        }
    }

    suspend fun exportSettingsBackup(): String = preferences.exportSettingsJson(settings.value)

    fun importSettingsBackup(jsonStr: String) {
        viewModelScope.launch {
            preferences.importSettingsJson(jsonStr)
                .onSuccess { showToast("Settings restored") }
                .onFailure { showToast("Invalid backup JSON") }
        }
    }

    private fun showToast(msg: String) {
        _playerState.update { it.copy(toastMessage = msg) }
    }

    fun consumeToast() {
        _playerState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        persistCurrentProgress()
        tickerJob?.cancel()
        sleepTimerJob?.cancel()
        castManager.stopDiscovery()
        httpServer.stop()
        audioFxEngine.release()
        soundPlayer.release()
        mediaControllerFuture?.let { MediaController.releaseFuture(it) }
        _exoPlayer?.removeListener(playerListener)
        _exoPlayer?.release()
        _exoPlayer = null
        super.onCleared()
    }
}
