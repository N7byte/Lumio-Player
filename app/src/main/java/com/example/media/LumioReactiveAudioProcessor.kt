package com.example.media

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sqrt

data class AudioTelemetry(
    val bands: List<Float> = List(16) { 0f },
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatPulse: Float = 0f
)

@OptIn(UnstableApi::class)
class LumioReactiveAudioProcessor : BaseAudioProcessor() {

    private val _telemetry = MutableStateFlow(AudioTelemetry())
    val telemetry: StateFlow<AudioTelemetry> = _telemetry.asStateFlow()

    private val smoothedBands = FloatArray(16)
    private var lpBass = 0f
    private var lpMid = 0f
    private var avgBass = 0.05f
    private var beatDecay = 0f
    private var lastEmitMs = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT &&
            inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT
        ) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        // Analyze a snapshot before copying forward
        val analyzeCopy = inputBuffer.duplicate()
        analyzePcm(analyzeCopy)

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    private fun analyzePcm(buffer: ByteBuffer) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastEmitMs < 32L) return
        lastEmitMs = now

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val isFloat = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        val bytesPerSample = if (isFloat) 4 else 2
        val frameBytes = channels * bytesPerSample
        val totalFrames = buffer.remaining() / frameBytes
        if (totalFrames <= 0) return

        val sampleCount = totalFrames.coerceAtMost(256)
        val step = (totalFrames / sampleCount).coerceAtLeast(1)

        var bassSumSq = 0f
        var midSumSq = 0f
        var highSumSq = 0f
        var totalSumSq = 0f
        var prevSample = 0f

        val rawBuckets = FloatArray(16)
        val bucketCounts = IntArray(16)

        val startPos = buffer.position()
        for (i in 0 until sampleCount) {
            val frameIdx = i * step
            val byteOffset = startPos + frameIdx * frameBytes
            if (byteOffset + bytesPerSample > buffer.limit()) break

            val sample: Float = if (isFloat) {
                buffer.getFloat(byteOffset).coerceIn(-1f, 1f)
            } else {
                (buffer.getShort(byteOffset).toFloat() / 32768f).coerceIn(-1f, 1f)
            }

            // Simple 3-band filter bank on audio samples
            lpBass += 0.14f * (sample - lpBass)
            lpMid += 0.42f * (sample - lpMid)
            val bass = lpBass
            val mid = lpMid - lpBass
            val high = sample - lpMid

            bassSumSq += bass * bass
            midSumSq += mid * mid
            highSumSq += high * high
            totalSumSq += sample * sample

            // Map spectral variation + zero-crossing rate into 16 visual bands
            val delta = abs(sample - prevSample)
            prevSample = sample
            val bandIdx = ((i * 16) / sampleCount).coerceIn(0, 15)
            val spectralWeight = when {
                bandIdx < 4 -> abs(bass) * 1.45f
                bandIdx < 10 -> abs(mid) * 1.85f + delta * 0.25f
                else -> abs(high) * 2.15f + delta * 0.45f
            }
            rawBuckets[bandIdx] += spectralWeight
            bucketCounts[bandIdx]++
        }

        val bassRms = (sqrt(bassSumSq / sampleCount) * 3.0f).coerceIn(0f, 1f)
        val midRms = (sqrt(midSumSq / sampleCount) * 3.4f).coerceIn(0f, 1f)
        val trebleRms = (sqrt(highSumSq / sampleCount) * 3.8f).coerceIn(0f, 1f)
        val overall = (sqrt(totalSumSq / sampleCount) * 2.8f).coerceIn(0f, 1f)

        // Dynamic beat impulse detection
        avgBass = avgBass * 0.90f + bassRms * 0.10f
        if (bassRms > avgBass * 1.28f && bassRms > 0.14f) {
            beatDecay = ((bassRms - avgBass) * 2.4f).coerceIn(0.35f, 1.0f)
        } else {
            beatDecay *= 0.82f
        }

        val outBands = MutableList(16) { idx ->
            val raw = if (bucketCounts[idx] > 0) {
                (rawBuckets[idx] / bucketCounts[idx] * 2.8f).coerceIn(0f, 1f)
            } else 0f
            val prev = smoothedBands[idx]
            val smooth = if (raw > prev) prev * 0.35f + raw * 0.65f else prev * 0.72f + raw * 0.28f
            smoothedBands[idx] = smooth
            smooth
        }

        _telemetry.value = AudioTelemetry(
            bands = outBands,
            bassEnergy = bassRms,
            midEnergy = midRms,
            trebleEnergy = trebleRms,
            overallEnergy = overall,
            beatPulse = beatDecay
        )
    }

    fun resetTelemetry() {
        smoothedBands.fill(0f)
        beatDecay = 0f
        _telemetry.value = AudioTelemetry()
    }

    override fun onReset() {
        super.onReset()
        resetTelemetry()
    }
}
