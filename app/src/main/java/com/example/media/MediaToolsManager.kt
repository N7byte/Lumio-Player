package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.example.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume

@OptIn(UnstableApi::class)
class MediaToolsManager(private val context: Context) {

    suspend fun captureScreenshot(
        video: VideoItem,
        positionMs: Long,
        textureBitmap: Bitmap? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = textureBitmap ?: run {
                val retriever = MediaMetadataRetriever()
                try {
                    if (video.uri.startsWith("http://") || video.uri.startsWith("https://")) {
                        retriever.setDataSource(video.uri, emptyMap())
                    } else {
                        retriever.setDataSource(context, Uri.parse(video.uri))
                    }
                    retriever.getFrameAtTime(positionMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { retriever.release() }
                }
            } ?: error("Unable to decode frame for screenshot")

            val outDir = File(context.getExternalFilesDir(null), "LumioScreenshots").apply { mkdirs() }
            val outFile = File(outDir, "lumio_snap_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            outFile
        }
    }

    suspend fun exportTrimmedClip(
        video: VideoItem,
        startMs: Long,
        endMs: Long,
        rotateDegrees: Float = 0f,
        flipHorizontal: Boolean = false,
        compress720p: Boolean = false
    ): Result<File> = withContext(Dispatchers.Main) {
        runCatching {
            val outDir = File(context.getExternalFilesDir(null), "LumioExports").apply { mkdirs() }
            val outFile = File(outDir, "lumio_clip_${System.currentTimeMillis()}.mp4")
            val clipping = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(startMs.coerceAtLeast(0L))
                .setEndPositionMs(endMs.coerceAtLeast(startMs + 1000L))
                .build()
            val mediaItem = MediaItem.Builder()
                .setUri(video.uri)
                .setClippingConfiguration(clipping)
                .build()

            val videoEffects = mutableListOf<Effect>()
            if (rotateDegrees != 0f || flipHorizontal) {
                val builder = ScaleAndRotateTransformation.Builder()
                if (rotateDegrees != 0f) builder.setRotationDegrees(rotateDegrees)
                if (flipHorizontal) builder.setScale(-1f, 1f)
                videoEffects.add(builder.build())
            }
            if (compress720p) {
                videoEffects.add(Presentation.createForHeight(720))
            }

            val edited = EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(emptyList(), videoEffects))
                .build()

            runTransformer(edited, outFile)
            outFile
        }
    }

    suspend fun extractAudioTrack(video: VideoItem): Result<File> = withContext(Dispatchers.Main) {
        runCatching {
            val outDir = File(context.getExternalFilesDir(null), "LumioAudio").apply { mkdirs() }
            val outFile = File(outDir, "${video.title.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.m4a")
            val mediaItem = MediaItem.fromUri(video.uri)
            val edited = EditedMediaItem.Builder(mediaItem)
                .setRemoveVideo(true)
                .build()
            runTransformer(edited, outFile)
            outFile
        }
    }

    private suspend fun runTransformer(editedMediaItem: EditedMediaItem, outFile: File) {
        suspendCancellableCoroutine<Unit> { cont ->
            val transformer = Transformer.Builder(context)
                .setLooper(Looper.getMainLooper())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (cont.isActive) {
                            cont.resumeWith(Result.failure(exportException))
                        }
                    }
                })
                .build()

            Handler(Looper.getMainLooper()).post {
                transformer.start(editedMediaItem, outFile.absolutePath)
            }
            cont.invokeOnCancellation {
                Handler(Looper.getMainLooper()).post { transformer.cancel() }
            }
        }
    }
}
