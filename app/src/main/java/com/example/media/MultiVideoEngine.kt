package com.example.media

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.opengl.GLES11Ext
import android.opengl.GLES32
import android.view.Surface
import com.example.model.CodecMode
import com.example.model.LayerType
import com.example.model.StudioLayer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/**
 * Multi-4K Video Engine:
 * - Zero-Copy Frame Transfer using MediaCodec + SurfaceTexture (GL_TEXTURE_EXTERNAL_OES).
 * - Supports 3-4+ concurrent video streams on independent background decoder threads,
 *   decoupled from UI & GL threads.
 * - Synchronizes mixed 24/30/60 FPS videos against AudioMasterClockEngine via presentationTimeUs.
 */
class MultiVideoEngine(
    private val context: Context,
    private val onNewFrameAvailable: () -> Unit
) {

    private class VideoDecoderStream(
        val layerId: String,
        val uriString: String,
        val textureId: Int,
        val surfaceTexture: SurfaceTexture,
        val surface: Surface
    ) {
        @Volatile var running = true
        @Volatile var targetLocalTimeUs = 0L
        @Volatile var lastRenderedPtsUs = -1L
        @Volatile var seekRequestedUs = -1L
        val frameAvailable = AtomicBoolean(false)
        var workerThread: Thread? = null
    }

    private val streams = ConcurrentHashMap<String, VideoDecoderStream>()

    @Volatile
    var codecMode: CodecMode = CodecMode.HARDWARE

    @Volatile
    var isPlaying: Boolean = false

    fun syncLayers(layers: List<StudioLayer>, maxConcurrent: Int) {
        val videoLayers = layers.filter { it.type == LayerType.VIDEO && it.mediaUri != null }
            .take(maxConcurrent.coerceAtLeast(1))

        val wantedIds = videoLayers.map { it.id }.toSet()
        // Release removed streams
        streams.keys.filter { it !in wantedIds }.forEach { removeId ->
            releaseStream(removeId)
        }

        // Create streams for new video layers (called on GL thread)
        for (layer in videoLayers) {
            if (!streams.containsKey(layer.id) && layer.mediaUri != null) {
                createStream(layer.id, layer.mediaUri)
            }
        }
    }

    private fun createStream(layerId: String, uriString: String) {
        val texIds = IntArray(1)
        GLES32.glGenTextures(1, texIds, 0)
        GLES32.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texIds[0])
        GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_WRAP_S, GLES32.GL_CLAMP_TO_EDGE)
        GLES32.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES32.GL_TEXTURE_WRAP_T, GLES32.GL_CLAMP_TO_EDGE)

        val st = SurfaceTexture(texIds[0])
        val surface = Surface(st)
        val stream = VideoDecoderStream(layerId, uriString, texIds[0], st, surface)
        st.setOnFrameAvailableListener {
            stream.frameAvailable.set(true)
            onNewFrameAvailable()
        }
        streams[layerId] = stream
        startDecoderThread(stream)
    }

    private fun startDecoderThread(stream: VideoDecoderStream) {
        stream.workerThread = thread(start = true, name = "VideoDecode-${stream.layerId.take(6)}") {
            var extractor: MediaExtractor? = null
            var codec: MediaCodec? = null
            try {
                val ex = MediaExtractor()
                ex.setDataSource(context, Uri.parse(stream.uriString), null)
                var videoTrackIdx = -1
                var format: MediaFormat? = null
                for (i in 0 until ex.trackCount) {
                    val fmt = ex.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("video/")) {
                        videoTrackIdx = i
                        format = fmt
                        break
                    }
                }
                if (videoTrackIdx < 0 || format == null) {
                    ex.release()
                    return@thread
                }
                ex.selectTrack(videoTrackIdx)
                val mime = format.getString(MediaFormat.KEY_MIME)!!
                val selectedCodecName = HardwareCapabilityInspector.selectCodecName(
                    mimeType = mime,
                    isEncoder = false,
                    preferHardware = codecMode == CodecMode.HARDWARE
                )
                val mc = if (selectedCodecName != null) {
                    MediaCodec.createByCodecName(selectedCodecName)
                } else {
                    MediaCodec.createDecoderByType(mime)
                }
                mc.configure(format, stream.surface, null, 0)
                mc.start()
                extractor = ex
                codec = mc

                val info = MediaCodec.BufferInfo()
                var sawInputEos = false

                while (stream.running) {
                    val seekReq = stream.seekRequestedUs
                    if (seekReq >= 0L) {
                        stream.seekRequestedUs = -1L
                        mc.flush()
                        ex.seekTo(seekReq, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                        sawInputEos = false
                        stream.lastRenderedPtsUs = -1L
                    }

                    if (!sawInputEos) {
                        val inIdx = mc.dequeueInputBuffer(5000)
                        if (inIdx >= 0) {
                            val buf = mc.getInputBuffer(inIdx)!!
                            val sampleSize = ex.readSampleData(buf, 0)
                            if (sampleSize < 0) {
                                mc.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                mc.queueInputBuffer(inIdx, 0, sampleSize, ex.sampleTime, 0)
                                ex.advance()
                            }
                        }
                    }

                    val outIdx = mc.dequeueOutputBuffer(info, 5000)
                    if (outIdx >= 0) {
                        val targetUs = stream.targetLocalTimeUs
                        val ptsUs = info.presentationTimeUs

                        // Wait until master clock catches up during active playback (syncs 24/30/60 FPS streams)
                        while (stream.running && isPlaying && ptsUs > stream.targetLocalTimeUs + 16_000L && stream.seekRequestedUs < 0) {
                            Thread.sleep(2)
                        }

                        val dropLateFrame = isPlaying && ptsUs < targetUs - 45_000L
                        val render = !dropLateFrame || stream.lastRenderedPtsUs < 0
                        mc.releaseOutputBuffer(outIdx, render)
                        if (render) {
                            stream.lastRenderedPtsUs = ptsUs
                        }

                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            if (isPlaying) {
                                // Hold at last frame until seek/loop
                                Thread.sleep(16)
                            }
                        }
                    } else if (!isPlaying) {
                        Thread.sleep(12)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                try { codec?.stop(); codec?.release() } catch (_: Throwable) {}
                try { extractor?.release() } catch (_: Throwable) {}
            }
        }
    }

    /**
     * Called from GL render thread before drawing: latches latest hardware frame zero-copy.
     */
    fun updateTexImagesAndTargets(layers: List<StudioLayer>, masterTimelineMs: Long) {
        for (layer in layers) {
            val stream = streams[layer.id] ?: continue
            val elapsedLayerMs = (masterTimelineMs - layer.startMs).coerceAtLeast(0L)
            val speedFactor = if (layer.speed.useGraph) {
                val normT = (elapsedLayerMs.toFloat() / layer.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                (0.25f + layer.speed.speedCurve.evaluate(normT) * 2.5f).coerceIn(0.25f, 5f)
            } else {
                layer.speed.speedMultiplier
            }
            val localUs = (elapsedLayerMs * 1000L * speedFactor).toLong()
            if (!isPlaying && kotlin.math.abs(localUs - stream.targetLocalTimeUs) > 80_000L) {
                stream.seekRequestedUs = localUs
            }
            stream.targetLocalTimeUs = localUs
            if (stream.frameAvailable.compareAndSet(true, false)) {
                try {
                    stream.surfaceTexture.updateTexImage()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun getExternalTextureId(layerId: String): Int = streams[layerId]?.textureId ?: 0

    fun seekAll(layers: List<StudioLayer>, timelineMs: Long) {
        for (layer in layers) {
            val stream = streams[layer.id] ?: continue
            val localUs = ((timelineMs - layer.startMs).coerceAtLeast(0L) * 1000L * layer.speed.speedMultiplier).toLong()
            stream.targetLocalTimeUs = localUs
            stream.seekRequestedUs = localUs
        }
    }

    private fun releaseStream(layerId: String) {
        streams.remove(layerId)?.let { st ->
            st.running = false
            try { st.workerThread?.join(200) } catch (_: Throwable) {}
            try { st.surface.release() } catch (_: Throwable) {}
            try { st.surfaceTexture.release() } catch (_: Throwable) {}
            GLES32.glDeleteTextures(1, intArrayOf(st.textureId), 0)
        }
    }

    fun releaseAll() {
        streams.keys.toList().forEach { releaseStream(it) }
    }
}
