package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import com.example.R

class LumioSoundPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null

    fun playIntroIfAllowed(enabled: Boolean) {
        if (!enabled) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }
        release()
        runCatching {
            val afd = context.resources.openRawResourceFd(R.raw.lumio_intro) ?: return
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build()
            )
            afd.use { descriptor ->
                mp.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            }
            mp.setVolume(0.85f, 0.85f)
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener {
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
            }
            mp.setOnErrorListener { player, _, _ ->
                player.release()
                if (mediaPlayer === player) mediaPlayer = null
                true
            }
            mediaPlayer = mp
            mp.prepareAsync()
        }
    }

    fun release() {
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }
}
