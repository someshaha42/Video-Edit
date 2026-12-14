package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Process
import com.example.model.LayerType
import com.example.model.StudioLayer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.roundToInt

/**
 * AudioTrack Master Clock Engine:
 * Runs on a dedicated background audio thread (completely detached from UI & GL threads).
 * Drives AudioTrack playback and exposes exact masterPositionUs so 24/30/60 FPS video
 * decoders stay frame-accurate with audio.
 */
class AudioMasterClockEngine(private val context: Context) {

    private val sampleRate = 44100
    private val channelCount = 2

    @Volatile
    private var isPlaying = false

    @Volatile
    private var baseStartTimeMs = 0L

    @Volatile
    private var totalDurationMs = 10_000L

    @Volatile
    private var masterMuted = false

    @Volatile
    private var activeLayers: List<StudioLayer> = emptyList()

    private var audioTrack: AudioTrack? = null
    private var audioThread: Thread? = null
    private var playbackStartedNano = 0L
    private var framesWrittenTotal = 0L

    fun updateTimeline(layers: List<StudioLayer>, durationMs: Long, muted: Boolean) {
        activeLayers = layers
        totalDurationMs = durationMs.coerceAtLeast(1000L)
        masterMuted = muted
    }

    fun start(fromTimeMs: Long, onPositionTickMs: (Long) -> Unit, onPlaybackCompleted: () -> Unit) {
        stop()
        baseStartTimeMs = fromTimeMs
        isPlaying = true
        framesWrittenTotal = 0L

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8192)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()
        playbackStartedNano = System.nanoTime()

        audioThread = thread(start = true, name = "StudioAudioMasterClock") {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val chunkSamples = 1024 // ~23.2ms per chunk
            val pcmShorts = ShortArray(chunkSamples * channelCount)
            val pcmBytes = ByteArray(pcmShorts.size * 2)
            val decoders = HashMap<String, PcmTrackReader>()

            try {
                // Pre-open audio readers for audio/video layers with unmuted audio
                activeLayers.filter {
                    !it.muted && it.mediaUri != null && (it.type == LayerType.AUDIO || it.type == LayerType.VIDEO)
                }.forEach { layer ->
                    layer.mediaUri?.let { uri ->
                        val localMs = (fromTimeMs - layer.startMs).coerceAtLeast(0L)
                        decoders[layer.id] = PcmTrackReader(context, uri, localMs * 1000L)
                    }
                }

                while (isPlaying) {
                    val posMs = getMasterPositionMs()
                    if (posMs >= totalDurationMs) {
                        isPlaying = false
                        onPlaybackCompleted()
                        break
                    }
                    onPositionTickMs(posMs)

                    pcmShorts.fill(0)
                    if (!masterMuted) {
                        for (layer in activeLayers) {
                            if (layer.muted) continue
                            if (posMs < layer.startMs || posMs > layer.startMs + layer.durationMs) continue
                            val reader = decoders[layer.id] ?: continue
                            reader.mixInto(pcmShorts, chunkSamples, layer.volume, layer.speed.speedMultiplier)
                        }
                    }

                    ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcmShorts)
                    val written = track.write(pcmBytes, 0, pcmBytes.size, AudioTrack.WRITE_BLOCKING)
                    if (written > 0) {
                        framesWrittenTotal += (written / (2 * channelCount))
                    }
                }
            } catch (_: Throwable) {
            } finally {
                decoders.values.forEach { it.release() }
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun getMasterPositionMs(): Long {
        val track = audioTrack
        if (!isPlaying || track == null) return baseStartTimeMs
        val headFrames = try {
            track.playbackHeadPosition.toLong() and 0xFFFFFFFFL
        } catch (_: Throwable) {
            0L
        }
        val audioClockMs = (headFrames * 1000L) / sampleRate
        val wallFallbackMs = (System.nanoTime() - playbackStartedNano) / 1_000_000L
        val elapsed = if (headFrames > 0) audioClockMs else wallFallbackMs
        return baseStartTimeMs + elapsed
    }

    fun getMasterPositionUs(): Long = getMasterPositionMs() * 1000L

    fun seekTo(timeMs: Long) {
        baseStartTimeMs = timeMs.coerceIn(0L, totalDurationMs)
    }

    fun stop() {
        isPlaying = false
        try {
            audioThread?.join(250)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        audioTrack = null
    }

    /**
     * Streams decoded PCM samples from an audio or video URI for AudioTrack mixing and AAC export.
     */
    class PcmTrackReader(
        context: Context,
        uriString: String,
        seekUs: Long
    ) {
        private var extractor: MediaExtractor? = null
        private var codec: MediaCodec? = null
        private var sourceSampleRate = 44100
        private var sourceChannels = 2
        private val pendingShorts = ArrayDeque<Short>(8192)
        private var eosInput = false
        private var eosOutput = false

        init {
            try {
                val ex = MediaExtractor()
                ex.setDataSource(context, Uri.parse(uriString), null)
                var audioIdx = -1
                var format: MediaFormat? = null
                for (i in 0 until ex.trackCount) {
                    val fmt = ex.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        audioIdx = i
                        format = fmt
                        break
                    }
                }
                if (audioIdx >= 0 && format != null) {
                    ex.selectTrack(audioIdx)
                    if (seekUs > 0L) ex.seekTo(seekUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    sourceSampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    sourceChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    val mime = format.getString(MediaFormat.KEY_MIME)!!
                    val c = MediaCodec.createDecoderByType(mime)
                    c.configure(format, null, null, 0)
                    c.start()
                    extractor = ex
                    codec = c
                } else {
                    ex.release()
                }
            } catch (_: Exception) {
                release()
            }
        }

        fun mixInto(
            destStereoShorts: ShortArray,
            stereoFrameCount: Int,
            volume: Float,
            speedMultiplier: Float = 1f
        ) {
            if (codec == null) return
            val speed = speedMultiplier.coerceIn(0.25f, 5.0f)
            val neededSourceFrames = ((stereoFrameCount * sourceSampleRate.toFloat() * speed) / 44100f)
                .roundToInt()
                .coerceAtLeast(1)
            val neededShorts = neededSourceFrames * sourceChannels
            while (pendingShorts.size < neededShorts && !eosOutput) {
                pumpDecoder()
            }
            val availFrames = pendingShorts.size / sourceChannels.coerceAtLeast(1)
            if (availFrames == 0) return

            val consumedFrames = neededSourceFrames.coerceAtMost(availFrames)
            val block = ShortArray(consumedFrames * sourceChannels)
            for (i in block.indices) {
                block[i] = pendingShorts.removeFirst()
            }

            val step = consumedFrames.toFloat() / stereoFrameCount.coerceAtLeast(1).toFloat()
            for (f in 0 until stereoFrameCount) {
                val srcFrame = (f * step).toInt().coerceIn(0, consumedFrames - 1)
                val l: Short
                val r: Short
                if (sourceChannels == 1) {
                    val s = block[srcFrame]
                    l = s; r = s
                } else {
                    val base = srcFrame * sourceChannels
                    l = block[base]
                    r = block[(base + 1).coerceAtMost(block.lastIndex)]
                }
                val idx = f * 2
                val mixedL = (destStereoShorts[idx] + l * volume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                val mixedR = (destStereoShorts[idx + 1] + r * volume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                destStereoShorts[idx] = mixedL.toShort()
                destStereoShorts[idx + 1] = mixedR.toShort()
            }
        }

        private fun pumpDecoder() {
            val c = codec ?: return
            val ex = extractor ?: return
            if (!eosInput) {
                val inIdx = c.dequeueInputBuffer(2000)
                if (inIdx >= 0) {
                    val buf = c.getInputBuffer(inIdx)!!
                    val size = ex.readSampleData(buf, 0)
                    if (size < 0) {
                        c.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        eosInput = true
                    } else {
                        c.queueInputBuffer(inIdx, 0, size, ex.sampleTime, 0)
                        ex.advance()
                    }
                }
            }
            val info = MediaCodec.BufferInfo()
            val outIdx = c.dequeueOutputBuffer(info, 2000)
            if (outIdx >= 0) {
                val outBuf = c.getOutputBuffer(outIdx)
                if (outBuf != null && info.size > 0) {
                    outBuf.position(info.offset)
                    outBuf.limit(info.offset + info.size)
                    val sb = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    while (sb.hasRemaining()) {
                        pendingShorts.addLast(sb.get())
                    }
                }
                c.releaseOutputBuffer(outIdx, false)
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    eosOutput = true
                }
            }
        }

        fun release() {
            try { codec?.stop(); codec?.release() } catch (_: Throwable) {}
            try { extractor?.release() } catch (_: Throwable) {}
            codec = null
            extractor = null
        }
    }
}
