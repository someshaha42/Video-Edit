package com.example.media

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import com.example.model.HardwareCapabilities

object HardwareCapabilityInspector {

    fun inspect(): HardwareCapabilities {
        val codecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        var bestEncoderName = "c2.android.avc.encoder"
        var bestEncoderMaxHeight = 1080
        var bestDecoderName = "c2.android.avc.decoder"
        var bestDecoderMaxHeight = 1080
        var hevcHw = false
        var max4kInstances = 3

        for (info in codecs) {
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                !info.name.startsWith("OMX.google.") && !info.name.startsWith("c2.android.")
            }

            for (type in info.supportedTypes) {
                if (type.equals("video/avc", ignoreCase = true) || type.equals("video/hevc", ignoreCase = true)) {
                    val caps = try {
                        info.getCapabilitiesForType(type)
                    } catch (_: Exception) {
                        null
                    } ?: continue
                    val vCaps = caps.videoCapabilities ?: continue
                    val maxH = vCaps.supportedHeights.upper

                    if (info.isEncoder) {
                        if (type.equals("video/hevc", ignoreCase = true) && isHw) {
                            hevcHw = true
                        }
                        if (isHw && maxH >= bestEncoderMaxHeight) {
                            bestEncoderMaxHeight = maxH
                            bestEncoderName = info.name
                        }
                    } else {
                        if (isHw && maxH >= bestDecoderMaxHeight) {
                            bestDecoderMaxHeight = maxH
                            bestDecoderName = info.name
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                max4kInstances = caps.maxSupportedInstances.coerceIn(1, 4)
                            }
                        }
                    }
                }
            }
        }

        return HardwareCapabilities(
            maxEncoderSummary = "$bestEncoderName (${bestEncoderMaxHeight}p)",
            maxDecoderSummary = "$bestDecoderName (${bestDecoderMaxHeight}p)",
            supportsHevcEncoder = hevcHw,
            max4kConcurrentStreams = if (bestDecoderMaxHeight >= 2160) max4kInstances else 2
        )
    }

    fun selectCodecName(mimeType: String, isEncoder: Boolean, preferHardware: Boolean): String? {
        val codecs = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        return codecs.firstOrNull { info ->
            if (info.isEncoder != isEncoder) return@firstOrNull false
            if (!info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }) return@firstOrNull false
            val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isHardwareAccelerated
            } else {
                !info.name.startsWith("OMX.google.") && !info.name.startsWith("c2.android.")
            }
            if (preferHardware) isHw else !isHw
        }?.name
    }
}
