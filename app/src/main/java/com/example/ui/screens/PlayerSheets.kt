package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import com.example.data.model.AspectRatioMode
import com.example.data.model.AudioEqConfig
import com.example.data.model.DecoderMode
import com.example.data.model.RepeatMode
import com.example.data.model.SubtitleStyleConfig
import com.example.data.model.VideoEnhancementConfig
import com.example.data.repository.OnlineSubtitleResult
import com.example.media.LumioAudioFxEngine
import com.example.ui.components.GlassSurface
import com.example.ui.components.LumioGlassSwitch
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalLumioTokens
import com.example.ui.theme.PoppinsFontFamily
import com.example.viewmodel.PlayerUiState
import com.example.viewmodel.TrackOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerControlSheet(
    state: PlayerUiState,
    subtitleStyle: SubtitleStyleConfig,
    onlineSubtitles: List<OnlineSubtitleResult>,
    onDismiss: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetAspectRatio: (AspectRatioMode) -> Unit,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSwitchDecoder: (DecoderMode) -> Unit,
    onSetAbA: () -> Unit,
    onSetAbB: () -> Unit,
    onClearAb: () -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCaptureSnapshot: () -> Unit,
    onUpdateAudio: ((AudioEqConfig) -> AudioEqConfig) -> Unit,
    onUpdateVideoEnhance: ((VideoEnhancementConfig) -> VideoEnhancementConfig) -> Unit,
    onToggleSubtitles: () -> Unit,
    onImportSubtitleUri: (Uri) -> Unit,
    onSearchOnlineSubtitles: (String) -> Unit,
    onUpdateSubtitleStyle: (SubtitleStyleConfig) -> Unit,
    onSelectTrack: (Int, TrackOption) -> Unit
) {
    val tokens = LocalLumioTokens.current
    val tabs = listOf("Playback", "Audio & EQ", "Subtitles", "Enhance")
    var activeTab by remember { mutableIntStateOf(0) }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onImportSubtitleUri) }
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0x990D0B24))
            .clickable(onClick = onDismiss)
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .clickable(enabled = false, onClick = {}),
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            fillColor = Color(0xEC1E184A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Player Controls",
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Done", color = tokens.accent, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Tab pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = idx == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tokens.accent else Color.White.copy(alpha = 0.10f))
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        0 -> PlaybackTab(
                            state = state,
                            onSetSpeed = onSetSpeed,
                            onSetAspectRatio = onSetAspectRatio,
                            onRotate90 = onRotate90,
                            onFlipHorizontal = onFlipHorizontal,
                            onCycleRepeat = onCycleRepeat,
                            onSwitchDecoder = onSwitchDecoder,
                            onSetAbA = onSetAbA,
                            onSetAbB = onSetAbB,
                            onClearAb = onClearAb,
                            onStepFrame = onStepFrame,
                            onStartSleepTimer = onStartSleepTimer,
                            onCaptureSnapshot = onCaptureSnapshot,
                            onSelectAudioTrack = { opt -> onSelectTrack(C.TRACK_TYPE_AUDIO, opt) }
                        )
                        1 -> AudioEqTab(
                            audioConfig = state.audioConfig,
                            onUpdateAudio = onUpdateAudio
                        )
                        2 -> SubtitlesTab(
                            state = state,
                            subtitleStyle = subtitleStyle,
                            onlineSubtitles = onlineSubtitles,
                            onToggleSubtitles = onToggleSubtitles,
                            onPickSubtitleFile = { subtitlePicker.launch(arrayOf("*/*")) },
                            onSearchOnline = onSearchOnlineSubtitles,
                            onUpdateStyle = onUpdateSubtitleStyle,
                            onSelectSubtitleTrack = { opt -> onSelectTrack(C.TRACK_TYPE_TEXT, opt) }
                        )
                        3 -> VideoEnhanceTab(
                            enhance = state.videoEnhancement,
                            onUpdateEnhance = onUpdateVideoEnhance
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackTab(
    state: PlayerUiState,
    onSetSpeed: (Float) -> Unit,
    onSetAspectRatio: (AspectRatioMode) -> Unit,
    onRotate90: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSwitchDecoder: (DecoderMode) -> Unit,
    onSetAbA: () -> Unit,
    onSetAbB: () -> Unit,
    onClearAb: () -> Unit,
    onStepFrame: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCaptureSnapshot: () -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit
) {
    val tokens = LocalLumioTokens.current

    Text("Speed: ${String.format("%.2fx", state.playbackSpeed)}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f).forEach { spd ->
            SheetChip("${spd}x", state.playbackSpeed == spd) { onSetSpeed(spd) }
        }
    }

    Text("Aspect Ratio & Transform", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AspectRatioMode.entries.forEach { mode ->
            SheetChip(mode.label, state.aspectRatioMode == mode) { onSetAspectRatio(mode) }
        }
        SheetChip("Rotate ${state.rotationDegrees.toInt()}°", state.rotationDegrees != 0f, onRotate90)
        SheetChip("Flip H", state.flippedHorizontal, onFlipHorizontal)
    }

    Text("A-B Loop & Frame Step", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetChip(
            label = state.abLoopStartMs?.let { "A: ${formatDuration(it)}" } ?: "Set A",
            selected = state.abLoopStartMs != null,
            onClick = onSetAbA
        )
        SheetChip(
            label = state.abLoopEndMs?.let { "B: ${formatDuration(it)}" } ?: "Set B",
            selected = state.abLoopEndMs != null,
            onClick = onSetAbB
        )
        if (state.abLoopStartMs != null || state.abLoopEndMs != null) {
            SheetChip("Clear A-B", false, onClearAb)
        }
        SheetChip("Frame -1", false) { onStepFrame(false) }
        SheetChip("Frame +1", false) { onStepFrame(true) }
        SheetChip("Screenshot", false, onCaptureSnapshot)
    }

    Text("Decoder, Repeat & Sleep Timer", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetChip("HW Decoder", state.decoderMode == DecoderMode.HARDWARE) { onSwitchDecoder(DecoderMode.HARDWARE) }
        SheetChip("SW Decoder", state.decoderMode == DecoderMode.SOFTWARE) { onSwitchDecoder(DecoderMode.SOFTWARE) }
        SheetChip("Repeat: ${state.repeatMode.name}", state.repeatMode != RepeatMode.NONE, onCycleRepeat)
        listOf(0, 15, 30, 60).forEach { mins ->
            SheetChip(if (mins == 0) "Sleep Off" else "${mins}m Sleep", false) { onStartSleepTimer(mins) }
        }
    }

    if (state.audioTracks.isNotEmpty()) {
        Text("Audio Tracks", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.audioTracks.forEach { track ->
                SheetChip(track.label, track.selected) { onSelectAudioTrack(track) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioEqTab(
    audioConfig: AudioEqConfig,
    onUpdateAudio: ((AudioEqConfig) -> AudioEqConfig) -> Unit
) {
    val tokens = LocalLumioTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Music Feel Stage (3D Disc & Spectrum)", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        LumioGlassSwitch(
            checked = audioConfig.musicFeelStage,
            onCheckedChange = { v -> onUpdateAudio { it.copy(musicFeelStage = v) } }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Live Beat & Edge Visualizer", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        LumioGlassSwitch(
            checked = audioConfig.beatVisualizerEnabled,
            onCheckedChange = { v -> onUpdateAudio { it.copy(beatVisualizerEnabled = v) } }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Audio-Only Background Mode", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        LumioGlassSwitch(
            checked = audioConfig.audioOnlyMode,
            onCheckedChange = { v -> onUpdateAudio { it.copy(audioOnlyMode = v) } }
        )
    }

    Text("EQ Presets", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LumioAudioFxEngine.presets.forEach { (name, levels) ->
            SheetChip(name, audioConfig.presetName == name) {
                onUpdateAudio { it.copy(presetName = name, bandLevelsMb = levels) }
            }
        }
    }

    LabeledSlider("Volume Boost (${audioConfig.volumeBoostPercent}%)", audioConfig.volumeBoostPercent.toFloat(), 100f..200f) { v ->
        onUpdateAudio { it.copy(volumeBoostPercent = v.toInt()) }
    }
    LabeledSlider("Bass Boost", audioConfig.bassBoostStrength.toFloat(), 0f..1000f) { v ->
        onUpdateAudio { it.copy(bassBoostStrength = v.toInt()) }
    }
    LabeledSlider("Virtualizer", audioConfig.virtualizerStrength.toFloat(), 0f..1000f) { v ->
        onUpdateAudio { it.copy(virtualizerStrength = v.toInt()) }
    }
    LabeledSlider("Audio Sync Delay (${audioConfig.audioDelayMs} ms)", audioConfig.audioDelayMs.toFloat(), -1000f..1000f) { v ->
        onUpdateAudio { it.copy(audioDelayMs = v.toLong()) }
    }

    Text("10-Band Equalizer", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val bandLabels = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1k", "2k", "4k", "8k", "16k")
    audioConfig.bandLevelsMb.forEachIndexed { idx, level ->
        LabeledSlider("${bandLabels.getOrElse(idx) { "B$idx" }} (${level / 100} dB)", level.toFloat(), -1200f..1200f) { v ->
            onUpdateAudio { cfg ->
                val mutable = cfg.bandLevelsMb.toMutableList()
                mutable[idx] = v.toInt()
                cfg.copy(presetName = "Custom", bandLevelsMb = mutable)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitlesTab(
    state: PlayerUiState,
    subtitleStyle: SubtitleStyleConfig,
    onlineSubtitles: List<OnlineSubtitleResult>,
    onToggleSubtitles: () -> Unit,
    onPickSubtitleFile: () -> Unit,
    onSearchOnline: (String) -> Unit,
    onUpdateStyle: (SubtitleStyleConfig) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit
) {
    val tokens = LocalLumioTokens.current
    var searchQuery by remember { mutableStateOf(state.currentVideo?.title.orEmpty()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Subtitles Enabled", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        LumioGlassSwitch(checked = state.subtitleEnabled, onCheckedChange = { onToggleSubtitles() })
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetChip("Load .SRT / .VTT / .ASS", false, onPickSubtitleFile)
        state.subtitleTracks.forEach { track ->
            SheetChip(track.label, track.selected) { onSelectSubtitleTrack(track) }
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("OpenSubtitles query") },
            singleLine = true,
            modifier = Modifier.weight(1f),
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
        )
        SheetChip("Search", true) { onSearchOnline(searchQuery) }
    }

    onlineSubtitles.take(4).forEach { sub ->
        Text("${sub.language.uppercase()} · ${sub.title}", color = tokens.accent, fontSize = 12.sp)
    }

    LabeledSlider("Text Size (${subtitleStyle.fontSizeSp.toInt()} sp)", subtitleStyle.fontSizeSp, 12f..32f) { v ->
        onUpdateStyle(subtitleStyle.copy(fontSizeSp = v))
    }
    LabeledSlider("Sync Delay (${subtitleStyle.syncDelayMs} ms)", subtitleStyle.syncDelayMs.toFloat(), -5000f..5000f) { v ->
        onUpdateStyle(subtitleStyle.copy(syncDelayMs = v.toLong()))
    }
    LabeledSlider("Background Opacity", subtitleStyle.bgAlpha, 0f..0.9f) { v ->
        onUpdateStyle(subtitleStyle.copy(bgAlpha = v))
    }
}

@Composable
private fun VideoEnhanceTab(
    enhance: VideoEnhancementConfig,
    onUpdateEnhance: ((VideoEnhancementConfig) -> VideoEnhancementConfig) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Night / Eye-Care Warm Filter", color = Color.White, fontSize = 14.sp)
        LumioGlassSwitch(
            checked = enhance.nightEyeCareFilter,
            onCheckedChange = { v -> onUpdateEnhance { it.copy(nightEyeCareFilter = v) } }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("FSR / Anime4K Upscaling Boost", color = Color.White, fontSize = 14.sp)
        LumioGlassSwitch(
            checked = enhance.upscalingShaderEnabled,
            onCheckedChange = { v -> onUpdateEnhance { it.copy(upscalingShaderEnabled = v) } }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("HDR -> SDR Tone Mapping", color = Color.White, fontSize = 14.sp)
        LumioGlassSwitch(
            checked = enhance.hdrToneMappingEnabled,
            onCheckedChange = { v -> onUpdateEnhance { it.copy(hdrToneMappingEnabled = v) } }
        )
    }

    LabeledSlider("Brightness", enhance.brightness, -0.4f..0.4f) { v -> onUpdateEnhance { it.copy(brightness = v) } }
    LabeledSlider("Contrast", enhance.contrast, 0.6f..1.6f) { v -> onUpdateEnhance { it.copy(contrast = v) } }
    LabeledSlider("Saturation", enhance.saturation, 0f..1.8f) { v -> onUpdateEnhance { it.copy(saturation = v) } }
    LabeledSlider("Sharpness", if (enhance.sharpnessEnabled) 1f else 0f, 0f..1f) { v ->
        onUpdateEnhance { it.copy(sharpnessEnabled = v > 0.5f) }
    }
}

@Composable
private fun SheetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalLumioTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) tokens.accent else Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val tokens = LocalLumioTokens.current
    Column {
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = tokens.accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}
