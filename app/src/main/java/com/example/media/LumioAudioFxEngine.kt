package com.example.media

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.data.model.AudioEqConfig

class LumioAudioFxEngine {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var boundSessionId: Int = 0

    fun attachToSession(audioSessionId: Int, config: AudioEqConfig) {
        if (audioSessionId <= 0) return
        if (boundSessionId != audioSessionId) {
            release()
            boundSessionId = audioSessionId
            runCatching {
                equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
            }
            runCatching {
                bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
            }
            runCatching {
                virtualizer = Virtualizer(0, audioSessionId).apply { enabled = true }
            }
            runCatching {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = true }
            }
        }
        applyConfig(config)
    }

    fun applyConfig(config: AudioEqConfig) {
        runCatching {
            equalizer?.let { eq ->
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (band in 0 until numBands) {
                    val mappedIdx = (band * config.bandLevelsMb.size / numBands.coerceAtLeast(1))
                        .coerceIn(0, config.bandLevelsMb.lastIndex)
                    val targetMb = config.bandLevelsMb[mappedIdx].coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(band.toShort(), targetMb.toShort())
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) {
                    bb.setStrength(config.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { virt ->
                if (virt.strengthSupported) {
                    virt.setStrength(config.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            loudnessEnhancer?.let { le ->
                // 100% = 0 mB, 200% = +1800 mB boost
                val gainMb = ((config.volumeBoostPercent - 100).coerceIn(0, 100) * 18)
                le.setTargetGain(gainMb)
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        boundSessionId = 0
    }

    companion object {
        val presets: Map<String, List<Int>> = mapOf(
            "Flat" to listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            "Cinema" to listOf(450, 350, 150, 0, -100, 100, 250, 350, 400, 300),
            "Bass Boost" to listOf(650, 550, 350, 150, 0, 0, 0, 100, 150, 200),
            "Vocal" to listOf(-200, -150, 0, 250, 450, 500, 350, 150, 0, -100),
            "Night" to listOf(-300, -150, 100, 250, 300, 250, 150, 0, -150, -300),
            "Electronic" to listOf(500, 400, 150, -100, -150, 100, 250, 400, 500, 450)
        )
    }
}
