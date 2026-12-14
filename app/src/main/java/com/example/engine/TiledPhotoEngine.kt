package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import android.opengl.GLES32
import android.opengl.GLUtils
import android.util.LruCache
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Unlimited Zoom Photo Engine:
 * Uses BitmapRegionDecoder + Mipmapping (glGenerateMipmap) + Tile-Based Rendering.
 * Never loads giant full-resolution bitmaps into RAM; decodes only visible viewport tiles
 * at the appropriate sample size for the active zoom level.
 */
class TiledPhotoEngine(private val context: Context) {

    data class PhotoInfo(
        val uri: String,
        val width: Int,
        val height: Int,
        val decoder: BitmapRegionDecoder?
    )

    data class TileDrawSpec(
        val textureId: Int,
        val normLeft: Float,
        val normTop: Float,
        val normRight: Float,
        val normBottom: Float
    )

    private val photoInfos = HashMap<String, PhotoInfo>()
    private val tileSizePx = 512

    // LRU GPU Texture Tile Cache (max 48 tiles in GPU memory to keep RAM/VRAM bounded)
    private val tileTextureCache = object : LruCache<String, Int>(48) {
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Int, newValue: Int?) {
            if (evicted && oldValue != 0) {
                GLES32.glDeleteTextures(1, intArrayOf(oldValue), 0)
            }
        }
    }

    fun getAspectRatio(uriString: String): Float {
        val info = getOrOpenInfo(uriString) ?: return 1f
        return if (info.height > 0) info.width.toFloat() / info.height.toFloat() else 1f
    }

    fun getVisibleTiles(
        uriString: String,
        zoomScale: Float,
        visibleNormLeft: Float = 0f,
        visibleNormTop: Float = 0f,
        visibleNormRight: Float = 1f,
        visibleNormBottom: Float = 1f
    ): List<TileDrawSpec> {
        val info = getOrOpenInfo(uriString) ?: return emptyList()
        if (info.width <= 0 || info.height <= 0) return emptyList()

        // Choose mip / sample level based on zoomScale so we never waste RAM when zoomed out
        val sampleSize = when {
            zoomScale >= 2.5f -> 1
            zoomScale >= 1.25f -> 2
            else -> if (max(info.width, info.height) > 2048) 4 else 2
        }

        val cols = ceil(info.width / tileSizePx.toFloat()).toInt().coerceAtLeast(1)
        val rows = ceil(info.height / tileSizePx.toFloat()).toInt().coerceAtLeast(1)

        // If image is small enough or low zoom, decode single mipmapped base tile for fast compositing
        if (cols == 1 && rows == 1) {
            val texId = getOrDecodeTile(info, 0, 0, info.width, info.height, sampleSize)
            return if (texId != 0) listOf(TileDrawSpec(texId, 0f, 0f, 1f, 1f)) else emptyList()
        }

        val minCol = floor(visibleNormLeft.coerceIn(0f, 1f) * cols).toInt().coerceIn(0, cols - 1)
        val maxCol = ceil(visibleNormRight.coerceIn(0f, 1f) * cols).toInt().coerceIn(1, cols)
        val minRow = floor(visibleNormTop.coerceIn(0f, 1f) * rows).toInt().coerceIn(0, rows - 1)
        val maxRow = ceil(visibleNormBottom.coerceIn(0f, 1f) * rows).toInt().coerceIn(1, rows)

        val result = ArrayList<TileDrawSpec>()
        for (r in minRow until maxRow) {
            for (c in minCol until maxCol) {
                val left = c * tileSizePx
                val top = r * tileSizePx
                val right = min(info.width, left + tileSizePx)
                val bottom = min(info.height, top + tileSizePx)
                val texId = getOrDecodeTile(info, left, top, right, bottom, sampleSize)
                if (texId != 0) {
                    result.add(
                        TileDrawSpec(
                            textureId = texId,
                            normLeft = left / info.width.toFloat(),
                            normTop = top / info.height.toFloat(),
                            normRight = right / info.width.toFloat(),
                            normBottom = bottom / info.height.toFloat()
                        )
                    )
                }
            }
        }
        return result
    }

    private fun getOrOpenInfo(uriString: String): PhotoInfo? {
        photoInfos[uriString]?.let { return it }
        return try {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val decoder = context.contentResolver.openInputStream(uri)?.use { stream ->
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(stream, false)
            }
            val info = PhotoInfo(
                uri = uriString,
                width = boundsOpts.outWidth.coerceAtLeast(1),
                height = boundsOpts.outHeight.coerceAtLeast(1),
                decoder = decoder
            )
            photoInfos[uriString] = info
            info
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrDecodeTile(
        info: PhotoInfo,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        sampleSize: Int
    ): Int {
        val key = "${info.uri}:$left:$top:$right:$bottom:$sampleSize"
        tileTextureCache.get(key)?.let { return it }

        val bmp: Bitmap = try {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            info.decoder?.decodeRegion(Rect(left, top, right, bottom), opts)
        } catch (_: Exception) {
            null
        } ?: return 0

        val texIds = IntArray(1)
        GLES32.glGenTextures(1, texIds, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texIds[0])
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_WRAP_S, GLES32.GL_CLAMP_TO_EDGE)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_WRAP_T, GLES32.GL_CLAMP_TO_EDGE)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR_MIPMAP_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, bmp, 0)
        GLES32.glGenerateMipmap(GLES32.GL_TEXTURE_2D)
        bmp.recycle()

        tileTextureCache.put(key, texIds[0])
        return texIds[0]
    }

    fun loadSimpleTexture(uriString: String, maxDim: Int = 1024): Int {
        val key = "simple:$uriString:$maxDim"
        tileTextureCache.get(key)?.let { return it }
        return try {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return 0

            val texIds = IntArray(1)
            GLES32.glGenTextures(1, texIds, 0)
            GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texIds[0])
            GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR_MIPMAP_LINEAR)
            GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
            GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, bmp, 0)
            GLES32.glGenerateMipmap(GLES32.GL_TEXTURE_2D)
            bmp.recycle()
            tileTextureCache.put(key, texIds[0])
            texIds[0]
        } catch (_: Exception) {
            0
        }
    }

    fun releaseAll() {
        tileTextureCache.evictAll()
        photoInfos.values.forEach { it.decoder?.recycle() }
        photoInfos.clear()
    }
}
