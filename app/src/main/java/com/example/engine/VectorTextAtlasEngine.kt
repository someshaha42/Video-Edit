package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES32
import android.opengl.GLUtils
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.FontRepository
import com.example.model.EffectParams
import com.example.model.TextAlignOption
import com.example.model.TextCaseOption
import com.example.model.TextLayerConfig
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lossless Vector Text (Dynamic High-Res SDF Glyph Atlas) & Custom Color Emoji Texture Atlas.
 * Decodes TTF glyphs & Apple/JoyPixels color emojis using Typeface.createFromFile(), Paint & StaticLayout,
 * builds an SDF atlas for text glyphs (razor-sharp at any zoom via GLSL fwidth()) and RGBA mipmapped
 * atlas for color emojis.
 */
class VectorTextAtlasEngine(private val context: Context) {

    private var program = 0
    private var uMvpLoc = -1
    private var uSdfAtlasLoc = -1
    private var uEmojiAtlasLoc = -1
    private var uTextColorLoc = -1
    private var uOutlineEnabledLoc = -1
    private var uOutlineColorLoc = -1
    private var uOutlineSecondaryColorLoc = -1
    private var uOutlineGradientModeLoc = -1
    private var uOutlineWidthLoc = -1
    private var uGlowEnabledLoc = -1
    private var uGlowColorLoc = -1
    private var uGlowSecondaryColorLoc = -1
    private var uGlowGradientModeLoc = -1
    private var uGlowSpreadLoc = -1
    private var uIsObliquePassLoc = -1
    private var uObliqueColorLoc = -1
    private var uObliqueSecondaryColorLoc = -1
    private var uObliqueGradientModeLoc = -1

    private val vao = IntArray(1)
    private val vbo = IntArray(1)
    private val ebo = IntArray(1)

    private val maxQuads = 512
    private val floatsPerVertex = 5 // x, y, u, v, isColorEmoji
    private val vertexData = FloatArray(maxQuads * 4 * floatsPerVertex)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val indexBuffer: ShortBuffer

    private val sdfTextures = IntArray(1)
    private val emojiTextures = IntArray(1)

    private data class AtlasEntry(
        val u0: Float, val v0: Float, val u1: Float, val v1: Float,
        val widthPx: Int, val heightPx: Int, val isColorEmoji: Boolean
    )

    private data class CachedTextAtlas(
        val key: String,
        val sdfTextureId: Int,
        val emojiTextureId: Int,
        val glyphMap: Map<String, AtlasEntry>,
        val totalWidth: Float,
        val totalHeight: Float,
        val placements: List<GlyphPlacement>
    )

    private data class GlyphPlacement(
        val token: String,
        val x: Float,
        val y: Float,
        val w: Float,
        val h: Float,
        val entry: AtlasEntry
    )

    private val atlasCache = HashMap<String, CachedTextAtlas>()

    init {
        val indices = ShortArray(maxQuads * 6)
        for (i in 0 until maxQuads) {
            val v = (i * 4).toShort()
            val idx = i * 6
            indices[idx] = v
            indices[idx + 1] = (v + 1).toShort()
            indices[idx + 2] = (v + 2).toShort()
            indices[idx + 3] = v
            indices[idx + 4] = (v + 2).toShort()
            indices[idx + 5] = (v + 3).toShort()
        }
        indexBuffer = GlShaderUtils.allocateShortBuffer(indices)
    }

    fun initGl() {
        program = GlShaderUtils.createProgram(
            GlShaderSources.TEXT_SDF_VERTEX_SHADER,
            GlShaderSources.TEXT_SDF_FRAGMENT_SHADER
        )
        uMvpLoc = GLES32.glGetUniformLocation(program, "uMVPMatrix")
        uSdfAtlasLoc = GLES32.glGetUniformLocation(program, "uSdfAtlas")
        uEmojiAtlasLoc = GLES32.glGetUniformLocation(program, "uEmojiAtlas")
        uTextColorLoc = GLES32.glGetUniformLocation(program, "uTextColor")
        uOutlineEnabledLoc = GLES32.glGetUniformLocation(program, "uOutlineEnabled")
        uOutlineColorLoc = GLES32.glGetUniformLocation(program, "uOutlineColor")
        uOutlineSecondaryColorLoc = GLES32.glGetUniformLocation(program, "uOutlineSecondaryColor")
        uOutlineGradientModeLoc = GLES32.glGetUniformLocation(program, "uOutlineGradientMode")
        uOutlineWidthLoc = GLES32.glGetUniformLocation(program, "uOutlineWidth")
        uGlowEnabledLoc = GLES32.glGetUniformLocation(program, "uGlowEnabled")
        uGlowColorLoc = GLES32.glGetUniformLocation(program, "uGlowColor")
        uGlowSecondaryColorLoc = GLES32.glGetUniformLocation(program, "uGlowSecondaryColor")
        uGlowGradientModeLoc = GLES32.glGetUniformLocation(program, "uGlowGradientMode")
        uGlowSpreadLoc = GLES32.glGetUniformLocation(program, "uGlowSpread")
        uIsObliquePassLoc = GLES32.glGetUniformLocation(program, "uIsObliquePass")
        uObliqueColorLoc = GLES32.glGetUniformLocation(program, "uObliqueColor")
        uObliqueSecondaryColorLoc = GLES32.glGetUniformLocation(program, "uObliqueSecondaryColor")
        uObliqueGradientModeLoc = GLES32.glGetUniformLocation(program, "uObliqueGradientMode")

        GLES32.glGenVertexArrays(1, vao, 0)
        GLES32.glGenBuffers(1, vbo, 0)
        GLES32.glGenBuffers(1, ebo, 0)

        GLES32.glBindVertexArray(vao[0])
        GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, vbo[0])
        GLES32.glBufferData(GLES32.GL_ARRAY_BUFFER, vertexData.size * 4, null, GLES32.GL_DYNAMIC_DRAW)
        GLES32.glBindBuffer(GLES32.GL_ELEMENT_ARRAY_BUFFER, ebo[0])
        GLES32.glBufferData(GLES32.GL_ELEMENT_ARRAY_BUFFER, indexBuffer.capacity() * 2, indexBuffer, GLES32.GL_STATIC_DRAW)

        val byteStride = floatsPerVertex * 4
        GLES32.glEnableVertexAttribArray(0)
        GLES32.glVertexAttribPointer(0, 2, GLES32.GL_FLOAT, false, byteStride, 0)
        GLES32.glEnableVertexAttribArray(1)
        GLES32.glVertexAttribPointer(1, 2, GLES32.GL_FLOAT, false, byteStride, 8)
        GLES32.glEnableVertexAttribArray(2)
        GLES32.glVertexAttribPointer(2, 1, GLES32.GL_FLOAT, false, byteStride, 16)
        GLES32.glBindVertexArray(0)
    }

    private val obliqueMvp = FloatArray(16)
    private val obliqueOffsetMat = FloatArray(16)

    fun measureTextBoxHalfSize(config: TextLayerConfig): Pair<Float, Float> {
        val formattedText = when (config.textCase) {
            TextCaseOption.UPPER -> config.text.uppercase()
            TextCaseOption.LOWER -> config.text.lowercase()
            TextCaseOption.TITLE -> config.text
        }
        val cacheKey = "${formattedText}|${config.fontId}|${config.fontPath}|${config.emojiFontPath}|" +
            "${config.isItalic}|${config.isUnderline}|${config.align}|${config.lineSpacing}|${config.letterSpacing}"
        val cached = atlasCache[cacheKey] ?: return 0.35f to 0.14f
        val scale = (config.fontSizeSp / 48f).coerceIn(0.25f, 4.0f) * 0.0022f
        return (cached.totalWidth * 0.5f * scale).coerceAtLeast(0.12f) to
            (cached.totalHeight * 0.5f * scale).coerceAtLeast(0.08f)
    }

    fun drawTextLayer(
        config: TextLayerConfig,
        effects: EffectParams,
        mvpMatrix: FloatArray,
        layerOpacity: Float
    ) {
        if (program == 0 || config.text.isBlank()) return
        val formattedText = when (config.textCase) {
            TextCaseOption.UPPER -> config.text.uppercase()
            TextCaseOption.LOWER -> config.text.lowercase()
            TextCaseOption.TITLE -> config.text
        }
        val cacheKey = "${formattedText}|${config.fontId}|${config.fontPath}|${config.emojiFontPath}|" +
            "${config.isItalic}|${config.isUnderline}|${config.align}|${config.lineSpacing}|${config.letterSpacing}"

        val cached = atlasCache[cacheKey] ?: buildAndUploadAtlas(cacheKey, formattedText, config).also {
            atlasCache[cacheKey] = it
        }
        if (cached.placements.isEmpty()) return

        val quadCount = cached.placements.size.coerceAtMost(maxQuads)
        val scale = (config.fontSizeSp / 48f).coerceIn(0.25f, 4.0f) * 0.0022f

        for (i in 0 until quadCount) {
            val g = cached.placements[i]
            val x0 = (g.x - cached.totalWidth * 0.5f) * scale
            val y0 = (cached.totalHeight * 0.5f - g.y) * scale
            val x1 = x0 + g.w * scale
            val y1 = y0 - g.h * scale
            val emojiFlag = if (g.entry.isColorEmoji) 1f else 0f

            val base = i * 4 * floatsPerVertex
            // TL
            vertexData[base] = x0; vertexData[base + 1] = y0
            vertexData[base + 2] = g.entry.u0; vertexData[base + 3] = g.entry.v0; vertexData[base + 4] = emojiFlag
            // BL
            vertexData[base + 5] = x0; vertexData[base + 6] = y1
            vertexData[base + 7] = g.entry.u0; vertexData[base + 8] = g.entry.v1; vertexData[base + 9] = emojiFlag
            // BR
            vertexData[base + 10] = x1; vertexData[base + 11] = y1
            vertexData[base + 12] = g.entry.u1; vertexData[base + 13] = g.entry.v1; vertexData[base + 14] = emojiFlag
            // TR
            vertexData[base + 15] = x1; vertexData[base + 16] = y0
            vertexData[base + 17] = g.entry.u1; vertexData[base + 18] = g.entry.v0; vertexData[base + 19] = emojiFlag
        }

        GLES32.glUseProgram(program)

        GLES32.glActiveTexture(GLES32.GL_TEXTURE0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, cached.sdfTextureId)
        GLES32.glUniform1i(uSdfAtlasLoc, 0)

        GLES32.glActiveTexture(GLES32.GL_TEXTURE1)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, cached.emojiTextureId)
        GLES32.glUniform1i(uEmojiAtlasLoc, 1)

        val c = config.textColorArgb
        GLES32.glUniform4f(
            uTextColorLoc,
            Color.red(c) / 255f,
            Color.green(c) / 255f,
            Color.blue(c) / 255f,
            Color.alpha(c) / 255f * layerOpacity
        )

        GLES32.glUniform1i(uOutlineEnabledLoc, if (effects.outlineEnabled) 1 else 0)
        val oc = effects.outlineColor.primaryColorArgb
        val oc2 = effects.outlineColor.secondaryColorArgb
        GLES32.glUniform4f(
            uOutlineColorLoc,
            Color.red(oc) / 255f, Color.green(oc) / 255f, Color.blue(oc) / 255f,
            effects.outlineColor.opacity * layerOpacity
        )
        GLES32.glUniform4f(
            uOutlineSecondaryColorLoc,
            Color.red(oc2) / 255f, Color.green(oc2) / 255f, Color.blue(oc2) / 255f,
            effects.outlineColor.opacity * layerOpacity
        )
        GLES32.glUniform1i(uOutlineGradientModeLoc, effects.outlineColor.mode.ordinal)
        GLES32.glUniform1f(uOutlineWidthLoc, effects.outlineWeight)

        GLES32.glUniform1i(uGlowEnabledLoc, if (effects.glowEnabled) 1 else 0)
        val gc = effects.glowColor.primaryColorArgb
        val gc2 = effects.glowColor.secondaryColorArgb
        GLES32.glUniform4f(
            uGlowColorLoc,
            Color.red(gc) / 255f, Color.green(gc) / 255f, Color.blue(gc) / 255f,
            effects.glowColor.opacity * layerOpacity
        )
        GLES32.glUniform4f(
            uGlowSecondaryColorLoc,
            Color.red(gc2) / 255f, Color.green(gc2) / 255f, Color.blue(gc2) / 255f,
            effects.glowColor.opacity * layerOpacity
        )
        GLES32.glUniform1i(uGlowGradientModeLoc, effects.glowColor.mode.ordinal)
        GLES32.glUniform1f(uGlowSpreadLoc, effects.glowSpread)

        val obc = effects.obliqueColor.primaryColorArgb
        val obc2 = effects.obliqueColor.secondaryColorArgb
        GLES32.glUniform4f(
            uObliqueColorLoc,
            Color.red(obc) / 255f, Color.green(obc) / 255f, Color.blue(obc) / 255f,
            effects.obliqueColor.opacity * layerOpacity
        )
        GLES32.glUniform4f(
            uObliqueSecondaryColorLoc,
            Color.red(obc2) / 255f, Color.green(obc2) / 255f, Color.blue(obc2) / 255f,
            effects.obliqueColor.opacity * layerOpacity
        )
        GLES32.glUniform1i(uObliqueGradientModeLoc, effects.obliqueColor.mode.ordinal)

        vertexBuffer.clear()
        vertexBuffer.put(vertexData, 0, quadCount * 4 * floatsPerVertex)
        vertexBuffer.position(0)

        GLES32.glBindVertexArray(vao[0])
        GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, vbo[0])
        GLES32.glBufferSubData(GLES32.GL_ARRAY_BUFFER, 0, quadCount * 4 * floatsPerVertex * 4, vertexBuffer)

        // Optional multi-step 3D Oblique extrusion pass behind text
        if (effects.obliqueEnabled && effects.obliqueDepth > 0.1f) {
            GLES32.glUniform1i(uIsObliquePassLoc, 1)
            val rad = Math.toRadians(effects.obliqueAngleDeg.toDouble())
            val dirX = kotlin.math.cos(rad).toFloat()
            val dirY = kotlin.math.sin(rad).toFloat()
            val steps = effects.obliqueDepth.toInt().coerceIn(2, 16)
            for (s in steps downTo 1) {
                val dist = s * 0.0055f
                android.opengl.Matrix.setIdentityM(obliqueOffsetMat, 0)
                android.opengl.Matrix.translateM(obliqueOffsetMat, 0, dirX * dist, -dirY * dist, 0f)
                android.opengl.Matrix.multiplyMM(obliqueMvp, 0, mvpMatrix, 0, obliqueOffsetMat, 0)
                GLES32.glUniformMatrix4fv(uMvpLoc, 1, false, obliqueMvp, 0)
                GLES32.glDrawElements(GLES32.GL_TRIANGLES, quadCount * 6, GLES32.GL_UNSIGNED_SHORT, 0)
            }
        }

        // Foreground SDF pass
        GLES32.glUniform1i(uIsObliquePassLoc, 0)
        GLES32.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES32.glDrawElements(GLES32.GL_TRIANGLES, quadCount * 6, GLES32.GL_UNSIGNED_SHORT, 0)
        GLES32.glBindVertexArray(0)
    }

    private fun buildAndUploadAtlas(
        key: String,
        text: String,
        config: TextLayerConfig
    ): CachedTextAtlas {
        val textTypeface = FontRepository.loadTypeface(context, config.fontId, config.fontPath)
        val emojiTypeface = config.emojiFontPath?.let { FontRepository.loadTypefaceFromPath(it) }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (config.isItalic) Typeface.create(textTypeface, Typeface.ITALIC) else textTypeface
            textSize = 96f
            color = Color.WHITE
            isUnderlineText = config.isUnderline
            letterSpacing = config.letterSpacing * 0.05f
        }

        val emojiPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = emojiTypeface ?: textTypeface
            textSize = 96f
            color = Color.WHITE
        }

        val tokens = splitIntoGraphemeTokens(text)
        val uniqueTokens = tokens.distinct().filter { it != "\n" }

        val sdfSize = 512
        val sdfBitmap = Bitmap.createBitmap(sdfSize, sdfSize, Bitmap.Config.ALPHA_8)
        val emojiBitmap = Bitmap.createBitmap(sdfSize, sdfSize, Bitmap.Config.ARGB_8888)
        val emojiCanvas = Canvas(emojiBitmap)

        var sdfX = 4
        var sdfY = 4
        var sdfRowH = 0
        var emojiX = 4
        var emojiY = 4
        var emojiRowH = 0

        val glyphMap = HashMap<String, AtlasEntry>()
        val padding = 10

        for (token in uniqueTokens) {
            val isEmoji = isEmojiToken(token)
            val paint = if (isEmoji) emojiPaint else textPaint
            val w = max(16, (paint.measureText(token) + padding * 2).toInt()).coerceAtMost(192)
            val fm = paint.fontMetrics
            val h = max(24, ((fm.descent - fm.ascent) + padding * 2).toInt()).coerceAtMost(192)

            if (isEmoji) {
                if (emojiX + w >= sdfSize) {
                    emojiX = 4
                    emojiY += emojiRowH + 4
                    emojiRowH = 0
                }
                if (emojiY + h < sdfSize) {
                    // Use StaticLayout to decode custom TTF color emojis faithfully
                    val layout = StaticLayout.Builder
                        .obtain(token, 0, token.length, emojiPaint, w)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .build()
                    emojiCanvas.save()
                    emojiCanvas.translate(emojiX.toFloat(), emojiY.toFloat() + padding * 0.4f)
                    layout.draw(emojiCanvas)
                    emojiCanvas.restore()

                    glyphMap[token] = AtlasEntry(
                        u0 = emojiX / sdfSize.toFloat(),
                        v0 = emojiY / sdfSize.toFloat(),
                        u1 = (emojiX + w) / sdfSize.toFloat(),
                        v1 = (emojiY + h) / sdfSize.toFloat(),
                        widthPx = w,
                        heightPx = h,
                        isColorEmoji = true
                    )
                    emojiX += w + 4
                    emojiRowH = max(emojiRowH, h)
                }
            } else {
                if (sdfX + w >= sdfSize) {
                    sdfX = 4
                    sdfY += sdfRowH + 4
                    sdfRowH = 0
                }
                if (sdfY + h < sdfSize) {
                    val temp = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
                    val c = Canvas(temp)
                    c.drawText(token, padding.toFloat(), -fm.ascent + padding, paint)
                    writeSdfPatch(temp, sdfBitmap, sdfX, sdfY, w, h, spread = 8f)
                    temp.recycle()

                    glyphMap[token] = AtlasEntry(
                        u0 = sdfX / sdfSize.toFloat(),
                        v0 = sdfY / sdfSize.toFloat(),
                        u1 = (sdfX + w) / sdfSize.toFloat(),
                        v1 = (sdfY + h) / sdfSize.toFloat(),
                        widthPx = w,
                        heightPx = h,
                        isColorEmoji = false
                    )
                    sdfX += w + 4
                    sdfRowH = max(sdfRowH, h)
                }
            }
        }

        // Upload both atlases to GPU with mipmapping for clean scaling
        val sdfTex = IntArray(1)
        GLES32.glGenTextures(1, sdfTex, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, sdfTex[0])
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, sdfBitmap, 0)
        sdfBitmap.recycle()

        val emojiTex = IntArray(1)
        GLES32.glGenTextures(1, emojiTex, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, emojiTex[0])
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR_MIPMAP_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, emojiBitmap, 0)
        GLES32.glGenerateMipmap(GLES32.GL_TEXTURE_2D)
        emojiBitmap.recycle()

        // Layout multi-line glyph placements
        val lines = text.split("\n")
        val lineEntries = lines.map { line ->
            splitIntoGraphemeTokens(line).mapNotNull { tk -> glyphMap[tk]?.let { tk to it } }
        }
        val lineWidths = lineEntries.map { line ->
            line.sumOf { (it.second.widthPx - padding * 1.5).toDouble() }.toFloat().coerceAtLeast(1f)
        }
        val maxLineWidth = lineWidths.maxOrNull() ?: 100f
        val lineHeightPx = 112f * config.lineSpacing
        val totalHeight = max(lineHeightPx, lines.size * lineHeightPx)

        val placements = ArrayList<GlyphPlacement>()
        lines.indices.forEach { li ->
            val lw = lineWidths[li]
            var cursorX = when (config.align) {
                TextAlignOption.LEFT -> 0f
                TextAlignOption.CENTER -> (maxLineWidth - lw) * 0.5f
                TextAlignOption.RIGHT -> maxLineWidth - lw
            }
            val cursorY = li * lineHeightPx
            for ((tk, entry) in lineEntries[li]) {
                placements.add(
                    GlyphPlacement(
                        token = tk,
                        x = cursorX,
                        y = cursorY,
                        w = entry.widthPx.toFloat(),
                        h = entry.heightPx.toFloat(),
                        entry = entry
                    )
                )
                cursorX += (entry.widthPx - padding * 1.5f) + config.letterSpacing * 2f
            }
        }

        return CachedTextAtlas(
            key = key,
            sdfTextureId = sdfTex[0],
            emojiTextureId = emojiTex[0],
            glyphMap = glyphMap,
            totalWidth = maxLineWidth,
            totalHeight = totalHeight,
            placements = placements
        )
    }

    private fun writeSdfPatch(
        srcAlpha: Bitmap,
        destAtlas: Bitmap,
        dx: Int,
        dy: Int,
        w: Int,
        h: Int,
        spread: Float
    ) {
        val srcPixels = ByteArray(w * h)
        srcAlpha.copyPixelsToBuffer(ByteBuffer.wrap(srcPixels))
        val outPixels = ByteArray(w * h)
        val rInt = spread.toInt()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val inside = (srcPixels[y * w + x].toInt() and 0xFF) > 127
                var minDistSq = rInt * rInt
                val yMin = max(0, y - rInt)
                val yMax = min(h - 1, y + rInt)
                val xMin = max(0, x - rInt)
                val xMax = min(w - 1, x + rInt)
                for (ny in yMin..yMax) {
                    val dySq = (ny - y) * (ny - y)
                    for (nx in xMin..xMax) {
                        val nInside = (srcPixels[ny * w + nx].toInt() and 0xFF) > 127
                        if (nInside != inside) {
                            val dSq = dySq + (nx - x) * (nx - x)
                            if (dSq < minDistSq) minDistSq = dSq
                        }
                    }
                }
                val dist = sqrt(minDistSq.toFloat()) / spread
                val signed = if (inside) 0.5f + 0.5f * dist else 0.5f - 0.5f * dist
                outPixels[y * w + x] = (signed.coerceIn(0f, 1f) * 255f).toInt().toByte()
            }
        }
        val patch = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        patch.copyPixelsFromBuffer(ByteBuffer.wrap(outPixels))
        val canvas = Canvas(destAtlas)
        canvas.drawBitmap(patch, dx.toFloat(), dy.toFloat(), null)
        patch.recycle()
    }

    private fun splitIntoGraphemeTokens(text: String): List<String> {
        val result = ArrayList<String>()
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            val charCount = Character.charCount(cp)
            // Group variation selectors / ZWJ sequences as one emoji token
            var end = i + charCount
            while (end < text.length) {
                val nextCp = Character.codePointAt(text, end)
                if (nextCp == 0xFE0F || nextCp == 0x200D) {
                    end += Character.charCount(nextCp)
                    if (nextCp == 0x200D && end < text.length) {
                        val after = Character.codePointAt(text, end)
                        end += Character.charCount(after)
                    }
                } else break
            }
            result.add(text.substring(i, end))
            i = end
        }
        return result
    }

    private fun isEmojiToken(token: String): Boolean {
        if (token.isEmpty()) return false
        val cp = Character.codePointAt(token, 0)
        return cp >= 0x1F000 || (cp in 0x2600..0x27BF)
    }

    fun release() {
        atlasCache.values.forEach {
            GLES32.glDeleteTextures(1, intArrayOf(it.sdfTextureId), 0)
            GLES32.glDeleteTextures(1, intArrayOf(it.emojiTextureId), 0)
        }
        atlasCache.clear()
        if (program != 0) GLES32.glDeleteProgram(program)
        GLES32.glDeleteVertexArrays(1, vao, 0)
        GLES32.glDeleteBuffers(1, vbo, 0)
        GLES32.glDeleteBuffers(1, ebo, 0)
    }
}
