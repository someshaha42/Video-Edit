package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES32
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import com.example.engine.StudioGlRenderer
import com.example.model.CodecMode
import com.example.model.ExportConfig
import com.example.model.ExportModeOption
import com.example.model.LayerType
import com.example.model.PreviewScale
import com.example.model.StudioProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean

/**
 * VideoExportEngine32:
 * Lossless-Quality Export Engine using pure Kotlin + OpenGL ES 3.2 + EGL14 + MediaCodec + MediaMuxer.
 * Zero screen recording, zero bitmap-per-frame video capture!
 *
 * 4-Step Pipeline:
 * 1. Encoder Setup (MediaCodec hardware encoder + createInputSurface + MediaMuxer)
 * 2. Off-screen EGL14 Setup bound to Encoder Input Surface
 * 3. Deterministic Frame-by-Frame GPU Render Loop with eglPresentationTimeANDROID & eglSwapBuffers
 * 4. AAC Audio Mixing & MediaMuxer Finalize
 */
class VideoExportEngine32(private val context: Context) {

    suspend fun export(
        project: StudioProject,
        config: ExportConfig,
        codecMode: CodecMode,
        currentTimeMs: Long,
        onProgress: (Float, String) -> Unit
    ): Result<String> = withContext(Dispatchers.Default) {
        when (config.modeOption) {
            ExportModeOption.CURRENT_FRAME_PNG -> exportCurrentFramePng(project, config, currentTimeMs, onProgress)
            ExportModeOption.AUDIO_ONLY -> exportAudioOnly(project, onProgress)
            ExportModeOption.VIDEO_FULL -> exportMp4Video(project, config, codecMode, onProgress)
        }
    }

    private fun exportMp4Video(
        project: StudioProject,
        config: ExportConfig,
        codecMode: CodecMode,
        onProgress: (Float, String) -> Unit
    ): Result<String> {
        val ratio = project.aspectRatio.ratio ?: (config.resolution.width.toFloat() / config.resolution.height.toFloat())
        val baseH = config.resolution.height
        val outHeight = baseH - (baseH % 2)
        val outWidth = ((outHeight * ratio).toInt().coerceAtLeast(320)).let { it - (it % 2) }
        val fps = config.frameRate.coerceIn(24, 60)
        val bitrateBps = (config.bitrateMbps * 1_000_000f).toInt().coerceAtLeast(1_000_000)

        val tempFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.mp4")
        var videoEncoder: MediaCodec? = null
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: Surface? = null
        var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        var renderer: StudioGlRenderer? = null
        val stepDecoders = HashMap<String, ExportVideoFrameStepper>()

        return try {
            onProgress(0.02f, "Step 1/4: Configuring Hardware Encoder & MediaMuxer...")
            val mime = config.codec.mimeType
            val videoFormat = MediaFormat.createVideoFormat(mime, outWidth, outHeight).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val selectedName = HardwareCapabilityInspector.selectCodecName(
                mimeType = mime,
                isEncoder = true,
                preferHardware = codecMode == CodecMode.HARDWARE
            )
            videoEncoder = if (selectedName != null) {
                MediaCodec.createByCodecName(selectedName)
            } else {
                MediaCodec.createEncoderByType(mime)
            }
            videoEncoder.configure(videoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = videoEncoder.createInputSurface()
            videoEncoder.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            // Step 2: EGL14 Off-Screen OpenGL ES 3.2 Setup bound to Encoder Input Surface
            onProgress(0.06f, "Step 2/4: Binding OpenGL ES 3.2 EGL14 Surface...")
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            EGL14.eglInitialize(eglDisplay, version, 0, version, 1)
            val attribList = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, 0x0040, // EGL_OPENGL_ES3_BIT_KHR
                0x3142, 1, // EGL_RECORDABLE_ANDROID
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)
            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
            eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], inputSurface, surfAttribs, 0)
            EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)

            renderer = StudioGlRenderer(
                context = context,
                externalTextureLookup = { layerId -> stepDecoders[layerId]?.textureId ?: 0 }
            ).apply {
                initGlResources()
                previewScale = PreviewScale.FULL
                this.project = project
            }

            // Prepare deterministic video steppers for all video layers
            project.layers.filter { it.type == LayerType.VIDEO && it.mediaUri != null }.forEach { layer ->
                stepDecoders[layer.id] = ExportVideoFrameStepper(context, layer.mediaUri!!)
            }

            // Configure AAC audio encoder if any audio/video layer has audio
            val hasAudio = project.layers.any {
                !it.muted && it.mediaUri != null && (it.type == LayerType.AUDIO || it.type == LayerType.VIDEO)
            }
            var audioTrackIndex = -1
            var videoTrackIndex = -1
            var muxerStarted = false

            if (hasAudio) {
                val audioFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 44100, 2).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                    setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                    setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                }
                audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
                audioEncoder.configure(audioFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                audioEncoder.start()
            }

            // Step 3: Deterministic Frame-by-Frame GPU Rendering Loop
            val totalDurationMs = project.totalDurationMs
            val totalFrames = ((totalDurationMs * fps) / 1000L).coerceAtLeast(1L)
            val bufferInfo = MediaCodec.BufferInfo()

            for (frameIdx in 0 until totalFrames) {
                val timeMs = (frameIdx * 1000L) / fps
                val ptsNs = (frameIdx * 1_000_000_000L) / fps
                renderer.currentTimeMs = timeMs

                // Step each active video layer to exact timestamp before GPU compositing
                project.layers.filter {
                    it.type == LayerType.VIDEO && it.visible && timeMs >= it.startMs && timeMs <= it.startMs + it.durationMs
                }.forEach { layer ->
                    val localUs = ((timeMs - layer.startMs) * 1000L * layer.speed.speedMultiplier).toLong()
                    stepDecoders[layer.id]?.stepToUs(localUs)
                }

                renderer.renderScene(outWidth, outHeight, targetFbo = 0)
                EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, ptsNs)
                EGL14.eglSwapBuffers(eglDisplay, eglSurface)

                // Drain video encoder packets (wait on format changed if needed)
                var drained = true
                while (drained) {
                    val outIdx = videoEncoder.dequeueOutputBuffer(bufferInfo, 0)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            videoTrackIndex = muxer.addTrack(videoEncoder.outputFormat)
                            if (!hasAudio || audioTrackIndex >= 0) {
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val buf = videoEncoder.getOutputBuffer(outIdx)!!
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                                buf.position(bufferInfo.offset)
                                buf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(videoTrackIndex, buf, bufferInfo)
                            }
                            videoEncoder.releaseOutputBuffer(outIdx, false)
                        }
                        else -> drained = false
                    }
                }

                val pct = 0.08f + (frameIdx.toFloat() / totalFrames.toFloat()) * 0.72f
                onProgress(pct, "Step 3/4: GPU Rendering Frame ${frameIdx + 1}/$totalFrames")
            }

            // Signal End Of Stream for Video Encoder & Drain remaining packets
            videoEncoder.signalEndOfInputStream()
            var videoDone = false
            while (!videoDone) {
                val outIdx = videoEncoder.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (videoTrackIndex < 0) {
                            videoTrackIndex = muxer.addTrack(videoEncoder.outputFormat)
                        }
                        if (!hasAudio) {
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = videoEncoder.getOutputBuffer(outIdx)!!
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            buf.position(bufferInfo.offset)
                            buf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(videoTrackIndex, buf, bufferInfo)
                        }
                        videoEncoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            videoDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                }
            }

            // Step 4: Audio Mixing & AAC Muxing
            if (hasAudio && audioEncoder != null) {
                onProgress(0.84f, "Step 4/4: Mixing Audio & Encoding AAC...")
                val activeMuxer = muxer
                encodeMixedAudioToMuxer(
                    project = project,
                    audioEncoder = audioEncoder,
                    muxer = activeMuxer,
                    startMuxerIfNeeded = { fmt ->
                        audioTrackIndex = activeMuxer.addTrack(fmt)
                        if (!muxerStarted && videoTrackIndex >= 0) {
                            activeMuxer.start()
                            muxerStarted = true
                        }
                    },
                    getAudioTrackIndex = { audioTrackIndex },
                    isMuxerStarted = { muxerStarted }
                )
            }

            onProgress(0.96f, "Finalizing MP4 in Gallery...")
            muxer.stop()
            muxer.release()
            muxer = null

            val savedUri = saveFileToMediaStore(
                tempFile = tempFile,
                displayName = "${project.name}_${System.currentTimeMillis()}.mp4",
                mimeType = "video/mp4",
                isVideo = true
            )
            tempFile.delete()
            onProgress(1f, "Export Complete")
            Result.success(savedUri)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            stepDecoders.values.forEach { it.release() }
            renderer?.release()
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            try { inputSurface?.release() } catch (_: Throwable) {}
            try { videoEncoder?.stop(); videoEncoder?.release() } catch (_: Throwable) {}
            try { audioEncoder?.stop(); audioEncoder?.release() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            tempFile.delete()
        }
    }

    private fun exportCurrentFramePng(
        project: StudioProject,
        config: ExportConfig,
        currentTimeMs: Long,
        onProgress: (Float, String) -> Unit
    ): Result<String> {
        val ratio = project.aspectRatio.ratio ?: 1f
        val outH = config.resolution.height.coerceAtMost(2160)
        val outW = (outH * ratio).toInt().coerceAtLeast(320)

        var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
        var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
        var renderer: StudioGlRenderer? = null
        val stepDecoders = HashMap<String, ExportVideoFrameStepper>()

        return try {
            onProgress(0.2f, "Rendering Frame on OpenGL ES 3.2...")
            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            EGL14.eglInitialize(eglDisplay, IntArray(2), 0, IntArray(2), 1)
            val attrib = intArrayOf(
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, 0x0040,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            EGL14.eglChooseConfig(eglDisplay, attrib, 0, configs, 0, 1, IntArray(1), 0)
            eglContext = EGL14.eglCreateContext(
                eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0
            )
            eglSurface = EGL14.eglCreatePbufferSurface(
                eglDisplay, configs[0],
                intArrayOf(EGL14.EGL_WIDTH, outW, EGL14.EGL_HEIGHT, outH, EGL14.EGL_NONE), 0
            )
            EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)

            renderer = StudioGlRenderer(
                context = context,
                externalTextureLookup = { id -> stepDecoders[id]?.textureId ?: 0 }
            ).apply {
                initGlResources()
                previewScale = PreviewScale.FULL
                this.project = project
                this.currentTimeMs = currentTimeMs
            }

            project.layers.filter { it.type == LayerType.VIDEO && it.mediaUri != null }.forEach { layer ->
                val stepper = ExportVideoFrameStepper(context, layer.mediaUri!!)
                stepper.stepToUs(((currentTimeMs - layer.startMs).coerceAtLeast(0L) * 1000L * layer.speed.speedMultiplier).toLong())
                stepDecoders[layer.id] = stepper
            }

            renderer.renderScene(outW, outH, targetFbo = 0)
            val buf = ByteBuffer.allocateDirect(outW * outH * 4).order(ByteOrder.LITTLE_ENDIAN)
            GLES32.glReadPixels(0, 0, outW, outH, GLES32.GL_RGBA, GLES32.GL_UNSIGNED_BYTE, buf)
            buf.rewind()

            val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            bmp.copyPixelsFromBuffer(buf)
            val matrix = android.graphics.Matrix().apply { postScale(1f, -1f) }
            val flipped = Bitmap.createBitmap(bmp, 0, 0, outW, outH, matrix, true)
            bmp.recycle()

            onProgress(0.8f, "Saving PNG...")
            val tmp = File(context.cacheDir, "frame_${System.currentTimeMillis()}.png")
            FileOutputStream(tmp).use { out ->
                flipped.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            flipped.recycle()
            val uri = saveFileToMediaStore(tmp, "${project.name}_frame.png", "image/png", isVideo = false)
            tmp.delete()
            onProgress(1f, "PNG Saved")
            Result.success(uri)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            stepDecoders.values.forEach { it.release() }
            renderer?.release()
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
        }
    }

    private fun exportAudioOnly(
        project: StudioProject,
        onProgress: (Float, String) -> Unit
    ): Result<String> {
        val tempFile = File(context.cacheDir, "audio_${System.currentTimeMillis()}.m4a")
        var audioEncoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        return try {
            onProgress(0.2f, "Encoding Mixed Audio Track...")
            val audioFmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, 44100, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 192_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            audioEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            audioEncoder.configure(audioFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            audioEncoder.start()
            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            var trackIdx = -1
            var started = false
            val activeMuxer = muxer
            encodeMixedAudioToMuxer(
                project = project,
                audioEncoder = audioEncoder,
                muxer = activeMuxer,
                startMuxerIfNeeded = { fmt ->
                    trackIdx = activeMuxer.addTrack(fmt)
                    activeMuxer.start()
                    started = true
                },
                getAudioTrackIndex = { trackIdx },
                isMuxerStarted = { started }
            )
            muxer.stop()
            muxer.release()
            muxer = null

            val uri = saveFileToMediaStore(tempFile, "${project.name}_audio.m4a", "audio/mp4", isVideo = false)
            tempFile.delete()
            onProgress(1f, "Audio Exported")
            Result.success(uri)
        } catch (e: Throwable) {
            Result.failure(e)
        } finally {
            try { audioEncoder?.stop(); audioEncoder?.release() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
            tempFile.delete()
        }
    }

    private fun encodeMixedAudioToMuxer(
        project: StudioProject,
        audioEncoder: MediaCodec,
        muxer: MediaMuxer,
        startMuxerIfNeeded: (MediaFormat) -> Unit,
        getAudioTrackIndex: () -> Int,
        isMuxerStarted: () -> Boolean
    ) {
        val sampleRate = 44100
        val chunkFrames = 1024
        val pcmShorts = ShortArray(chunkFrames * 2)
        val pcmBytes = ByteArray(pcmShorts.size * 2)

        val readers = project.layers.filter {
            !it.muted && it.mediaUri != null && (it.type == LayerType.AUDIO || it.type == LayerType.VIDEO)
        }.associate { it.id to AudioMasterClockEngine.PcmTrackReader(context, it.mediaUri!!, 0L) }

        val totalSamples = (project.totalDurationMs * sampleRate) / 1000L
        var writtenSamples = 0L
        val info = MediaCodec.BufferInfo()
        var eosSent = false
        var eosDone = false

        try {
            while (!eosDone) {
                if (!eosSent) {
                    val inIdx = audioEncoder.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val buf = audioEncoder.getInputBuffer(inIdx)!!
                        if (writtenSamples >= totalSamples) {
                            audioEncoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eosSent = true
                        } else {
                            val currentMs = (writtenSamples * 1000L) / sampleRate
                            pcmShorts.fill(0)
                            for (layer in project.layers) {
                                if (layer.muted || currentMs < layer.startMs || currentMs > layer.startMs + layer.durationMs) continue
                                readers[layer.id]?.mixInto(pcmShorts, chunkFrames, layer.volume, layer.speed.speedMultiplier)
                            }
                            ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcmShorts)
                            buf.clear()
                            buf.put(pcmBytes)
                            val ptsUs = (writtenSamples * 1_000_000L) / sampleRate
                            audioEncoder.queueInputBuffer(inIdx, 0, pcmBytes.size, ptsUs, 0)
                            writtenSamples += chunkFrames
                        }
                    }
                }
                val outIdx = audioEncoder.dequeueOutputBuffer(info, 5000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        startMuxerIfNeeded(audioEncoder.outputFormat)
                    }
                    outIdx >= 0 -> {
                        val outBuf = audioEncoder.getOutputBuffer(outIdx)!!
                        if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0 && isMuxerStarted()) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            muxer.writeSampleData(getAudioTrackIndex(), outBuf, info)
                        }
                        audioEncoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            eosDone = true
                        }
                    }
                }
            }
        } finally {
            readers.values.forEach { it.release() }
        }
    }

    private fun saveFileToMediaStore(
        tempFile: File,
        displayName: String,
        mimeType: String,
        isVideo: Boolean
    ): String {
        val resolver = context.contentResolver
        val collection = when {
            isVideo -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            mimeType.startsWith("image/") -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val relativeDir = when {
            isVideo -> "${Environment.DIRECTORY_MOVIES}/RenderStudio"
            mimeType.startsWith("image/") -> "${Environment.DIRECTORY_PICTURES}/RenderStudio"
            else -> "${Environment.DIRECTORY_MUSIC}/RenderStudio"
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(collection, values)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { out ->
                tempFile.inputStream().use { inp -> inp.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            return uri.toString()
        }

        // Fallback to app-scoped files directory
        val fallbackDir = File(context.filesDir, "exports").apply { mkdirs() }
        val fallbackFile = File(fallbackDir, displayName)
        tempFile.copyTo(fallbackFile, overwrite = true)
        return Uri.fromFile(fallbackFile).toString()
    }

    /**
     * Synchronous deterministic video frame stepper for off-screen export on EGL14 thread.
     */
    private class ExportVideoFrameStepper(context: Context, uriString: String) {
        val textureId: Int
        private val surfaceTexture: SurfaceTexture
        private val surface: Surface
        private var extractor: MediaExtractor? = null
        private var codec: MediaCodec? = null
        private val frameAvailable = AtomicBoolean(false)
        private var lastPtsUs = -1L

        init {
            val tex = IntArray(1)
            GLES32.glGenTextures(1, tex, 0)
            textureId = tex[0]
            GLES32.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
            GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
            GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)

            surfaceTexture = SurfaceTexture(textureId)
            surface = Surface(surfaceTexture)
            surfaceTexture.setOnFrameAvailableListener { frameAvailable.set(true) }

            try {
                val ex = MediaExtractor()
                ex.setDataSource(context, Uri.parse(uriString), null)
                for (i in 0 until ex.trackCount) {
                    val fmt = ex.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("video/")) {
                        ex.selectTrack(i)
                        val c = MediaCodec.createDecoderByType(mime)
                        c.configure(fmt, surface, null, 0)
                        c.start()
                        extractor = ex
                        codec = c
                        break
                    }
                }
            } catch (_: Throwable) {
            }
        }

        fun stepToUs(targetUs: Long) {
            val c = codec ?: return
            val ex = extractor ?: return
            if (lastPtsUs in 0..targetUs && targetUs - lastPtsUs < 15_000L) return
            if (lastPtsUs > targetUs) {
                c.flush()
                ex.seekTo(targetUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                lastPtsUs = -1L
            }

            val info = MediaCodec.BufferInfo()
            var attempts = 0
            while (attempts++ < 60) {
                val inIdx = c.dequeueInputBuffer(2000)
                if (inIdx >= 0) {
                    val buf = c.getInputBuffer(inIdx)!!
                    val sz = ex.readSampleData(buf, 0)
                    if (sz < 0) {
                        c.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    } else {
                        c.queueInputBuffer(inIdx, 0, sz, ex.sampleTime, 0)
                        ex.advance()
                    }
                }
                val outIdx = c.dequeueOutputBuffer(info, 4000)
                if (outIdx >= 0) {
                    val render = info.presentationTimeUs >= targetUs - 16_000L
                    c.releaseOutputBuffer(outIdx, render)
                    lastPtsUs = info.presentationTimeUs
                    if (render) {
                        if (frameAvailable.compareAndSet(true, false)) {
                            surfaceTexture.updateTexImage()
                        } else {
                            try { surfaceTexture.updateTexImage() } catch (_: Throwable) {}
                        }
                        break
                    }
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        fun release() {
            try { codec?.stop(); codec?.release() } catch (_: Throwable) {}
            try { extractor?.release() } catch (_: Throwable) {}
            try { surface.release() } catch (_: Throwable) {}
            try { surfaceTexture.release() } catch (_: Throwable) {}
            GLES32.glDeleteTextures(1, intArrayOf(textureId), 0)
        }
    }
}
