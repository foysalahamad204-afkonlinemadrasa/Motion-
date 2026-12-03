package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.engine.CanvasRenderer
import com.example.engine.Project
import com.example.i18n.BnStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.max

data class ExportSettings(
    val ratioLabel: String = "৯:১৬", // ৯:১৬ | ১৬:৯ | ১:১ | ৪:৫
    val quality: String = "৭২০p",    // ৭২০p | ১০৮০p (Reference Screenshot 2 default: ৭২০p)
    val fps: Int = 30,              // 24 | 30 | 60
    val wholeProject: Boolean = true,
    val singleSceneIndex: Int = 0
) {
    fun resolveDimensions(): Pair<Int, Int> {
        val is720 = quality == "৭২০p"
        return when (ratioLabel) {
            "১৬:৯" -> if (is720) 1280 to 720 else 1920 to 1080
            "১:১" -> if (is720) 720 to 720 else 1080 to 1080
            "৪:৫" -> if (is720) 720 to 900 else 1080 to 1350
            "৪:৩" -> if (is720) 960 to 720 else 1440 to 1080
            "২১:৯" -> if (is720) 1680 to 720 else 2520 to 1080
            else -> if (is720) 720 to 1280 else 1080 to 1920
        }
    }
}

sealed class ExportStatus {
    data object Idle : ExportStatus()
    data class Running(
        val progressPercent: Int,
        val currentFrame: Int,
        val totalFrames: Int,
        val estimatedRemainingSec: Int
    ) : ExportStatus()
    data class Completed(
        val file: File,
        val width: Int,
        val height: Int,
        val durationSec: Float,
        val sizeBytes: Long
    ) : ExportStatus()
    data class Error(val messageBn: String) : ExportStatus()
}

object Mp4VideoExporter {

    private const val MIME_TYPE_AVC = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val TIMEOUT_US = 10_000L

    private class EncoderDrainState(
        val frameStepUs: Long
    ) {
        var trackIndex: Int = -1
        var muxerStarted: Boolean = false
        var samplesWritten: Int = 0
        var outputFrameIndex: Long = 0L
        var lastPtsUs: Long = -frameStepUs
    }

    /**
     * Frame-exact H.264 MP4 exporter stepping time by 1/fps and rendering each frame via CanvasRenderer.renderFrame.
     */
    suspend fun exportProjectToMp4(
        context: Context,
        project: Project,
        settings: ExportSettings,
        onStatus: (ExportStatus) -> Unit
    ): Result<File> = withContext(Dispatchers.Default) {
        val (targetW, targetH) = settings.resolveDimensions()
        // MediaCodec requires multiples of 16 for optimal hardware/software H.264 compatibility
        val width = ((targetW + 15) / 16) * 16
        val height = ((targetH + 15) / 16) * 16
        val fps = settings.fps.coerceIn(24, 60)
        val frameStepUs = (1_000_000L / fps.toLong()).coerceAtLeast(1_000L)

        val startTimeSec: Float
        val durationSec: Float
        if (settings.wholeProject || project.scenes.isEmpty()) {
            startTimeSec = 0f
            durationSec = project.totalDuration.coerceIn(1f, 60f)
        } else {
            val idx = settings.singleSceneIndex.coerceIn(0, project.scenes.lastIndex)
            var offset = 0f
            for (i in 0 until idx) offset += project.scenes[i].duration
            startTimeSec = offset
            durationSec = project.scenes[idx].duration.coerceIn(1f, 60f)
        }

        val totalFrames = max(2, (durationSec * fps).toInt())
        val outFile = File(context.cacheDir, "automation_bangla_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        var encoder: MediaCodec? = null
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        val drainState = EncoderDrainState(frameStepUs = frameStepUs)

        try {
            val bitrate = if (settings.quality == "৭২০p") 3_500_000 else 6_500_000
            val format = MediaFormat.createVideoFormat(MIME_TYPE_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MIME_TYPE_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = encoder.createInputSurface()
            inputSurface = surface
            encoder.start()

            val mediaMuxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = mediaMuxer
            val bufferInfo = MediaCodec.BufferInfo()

            val exportStartedMs = System.currentTimeMillis()

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timeSec = startTimeSec + (frameIdx.toFloat() / fps.toFloat())
                val surfaceCanvas = surface.lockCanvas(null)
                try {
                    CanvasRenderer.renderFrame(
                        context = context,
                        project = project,
                        timeInSeconds = timeSec,
                        canvas = surfaceCanvas,
                        viewportWidth = width.toFloat(),
                        viewportHeight = height.toFloat(),
                        selectedLayerId = null,
                        showSelectionOverlay = false
                    )
                } finally {
                    surface.unlockCanvasAndPost(surfaceCanvas)
                }

                drainEncoder(
                    encoder = encoder,
                    muxer = mediaMuxer,
                    bufferInfo = bufferInfo,
                    state = drainState,
                    endOfStream = false
                )

                val percent = (((frameIdx + 1) * 100f) / totalFrames).toInt().coerceIn(1, 99)
                val elapsedSec = ((System.currentTimeMillis() - exportStartedMs) / 1000f).coerceAtLeast(0.1f)
                val framesPerSec = (frameIdx + 1) / elapsedSec
                val remainingFrames = totalFrames - (frameIdx + 1)
                val estRemSec = (remainingFrames / framesPerSec.coerceAtLeast(1f)).toInt()

                onStatus(
                    ExportStatus.Running(
                        progressPercent = percent,
                        currentFrame = frameIdx + 1,
                        totalFrames = totalFrames,
                        estimatedRemainingSec = estRemSec
                    )
                )
            }

            // Signal EOS and drain all remaining buffered frames with strictly increasing timestamps
            encoder.signalEndOfInputStream()
            drainEncoder(
                encoder = encoder,
                muxer = mediaMuxer,
                bufferInfo = bufferInfo,
                state = drainState,
                endOfStream = true
            )

            try {
                surface.release()
            } catch (_: Exception) {
            }
            inputSurface = null

            try {
                encoder.stop()
            } catch (_: Exception) {
            }
            try {
                encoder.release()
            } catch (_: Exception) {
            }
            encoder = null

            if (drainState.muxerStarted && drainState.samplesWritten > 0) {
                drainState.muxerStarted = false
                mediaMuxer.stop()
            }
            drainState.muxerStarted = false
            mediaMuxer.release()
            muxer = null

            onStatus(
                ExportStatus.Completed(
                    file = outFile,
                    width = width,
                    height = height,
                    durationSec = durationSec,
                    sizeBytes = outFile.length()
                )
            )
            Result.success(outFile)
        } catch (e: CancellationException) {
            outFile.delete()
            onStatus(ExportStatus.Idle)
            throw e
        } catch (e: Exception) {
            val errBn = "ভিডিও এক্সপোর্ট ব্যর্থ হয়েছে: ${e.localizedMessage ?: "কোডেক ত্রুটি"}"
            onStatus(ExportStatus.Error(errBn))
            Result.failure(Exception(errBn))
        } finally {
            try {
                inputSurface?.release()
            } catch (_: Exception) {
            }
            try {
                encoder?.stop()
            } catch (_: Exception) {
            }
            try {
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                if (drainState.muxerStarted && drainState.samplesWritten > 0) {
                    drainState.muxerStarted = false
                    muxer?.stop()
                }
            } catch (_: Exception) {
            }
            try {
                drainState.muxerStarted = false
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        state: EncoderDrainState,
        endOfStream: Boolean
    ) {
        var eosEmptyRetries = 0
        val maxEosEmptyRetries = 250 // up to 2.5s max wait at EOS

        while (true) {
            val outIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
            if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) {
                    break
                } else {
                    eosEmptyRetries++
                    if (eosEmptyRetries >= maxEosEmptyRetries) {
                        break
                    }
                }
            } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (!state.muxerStarted) {
                    val newFormat = encoder.outputFormat
                    state.trackIndex = muxer.addTrack(newFormat)
                    muxer.start()
                    state.muxerStarted = true
                }
            } else if (outIndex >= 0) {
                eosEmptyRetries = 0
                val encodedData: ByteBuffer? = encoder.getOutputBuffer(outIndex)
                val isCodecConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                val isEos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0

                if (isCodecConfig) {
                    bufferInfo.size = 0
                }

                if (encodedData != null && bufferInfo.size > 0 && state.muxerStarted && state.trackIndex >= 0) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)

                    // Guarantee strictly monotonically increasing presentationTimeUs for every written sample
                    val computedPtsUs = state.outputFrameIndex * state.frameStepUs
                    val safePtsUs = max(state.lastPtsUs + state.frameStepUs, computedPtsUs)
                    state.lastPtsUs = safePtsUs
                    state.outputFrameIndex++

                    val writeInfo = MediaCodec.BufferInfo().apply {
                        val keyFrameFlag = bufferInfo.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME
                        set(bufferInfo.offset, bufferInfo.size, safePtsUs, keyFrameFlag)
                    }
                    muxer.writeSampleData(state.trackIndex, encodedData, writeInfo)
                    state.samplesWritten++
                }

                encoder.releaseOutputBuffer(outIndex, false)
                if (isEos) {
                    break
                }
            }
        }
    }

    /**
     * Saves the exported MP4 video into the device's public Movies/Downloads collection via MediaStore.
     */
    suspend fun saveMp4ToGallery(context: Context, sourceFile: File, title: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "${title.replace(" ", "_")}_${System.currentTimeMillis()}.mp4"
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/AutomationBangla")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                }

                val resolver = context.contentResolver
                val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }

                val itemUri = resolver.insert(collection, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { outStream ->
                        sourceFile.inputStream().use { inStream ->
                            inStream.copyTo(outStream)
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Video.Media.IS_PENDING, 0)
                        resolver.update(itemUri, values, null, null)
                    }
                    Result.success("ভিডিও গ্যালারিতে সংরক্ষিত হয়েছে ($fileName)")
                } else {
                    val fallbackDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                    val dest = File(fallbackDir, fileName)
                    sourceFile.copyTo(dest, overwrite = true)
                    Result.success("ভিডিও সংরক্ষিত হয়েছে: ${dest.name}")
                }
            } catch (e: Exception) {
                Result.failure(Exception("ডাউনলোড ব্যর্থ হয়েছে: ${e.localizedMessage}"))
            }
        }

    fun shareMp4File(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "ভিডিও শেয়ার করুন").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }
}
