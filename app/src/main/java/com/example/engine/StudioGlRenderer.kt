package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES11Ext
import android.opengl.GLES32
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.model.BlendModeType
import com.example.model.BrushStyle
import com.example.model.CanvasBackgroundType
import com.example.model.ColorFillMode
import com.example.model.ColorSpec
import com.example.model.EditorToolId
import com.example.model.LayerKeyframe
import com.example.model.LayerType
import com.example.model.PreviewScale
import com.example.model.StudioLayer
import com.example.model.StudioProject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Core Native OpenGL ES 3.2 Renderer.
 * - Pre-allocates VAO, VBO, EBO, and MVP matrices (ZERO FloatBuffer/ByteBuffer allocation inside onDrawFrame).
 * - Uses Matrix.perspectiveM + GPU vertex shader uMVPMatrix for 3D transforms.
 * - Uses GLES32.glDrawElements on a 12x12 subdivision mesh for Perspective Corner-Pin + 3D + Tile compositing.
 * - Integrates MultiVideoEngine (Zero-Copy SurfaceTexture OES), TiledPhotoEngine, SplineDrawingEngine,
 *   and VectorTextAtlasEngine.
 */
class StudioGlRenderer(
    private val context: Context,
    private val externalTextureLookup: (layerId: String) -> Int = { 0 },
    private val onSurfaceReady: () -> Unit = {},
    private val onFrameRendered: () -> Unit = {}
) : GLSurfaceView.Renderer {

    @Volatile
    var project: StudioProject? = null

    @Volatile
    var currentTimeMs: Long = 0L

    @Volatile
    var previewScale: PreviewScale = PreviewScale.FULL

    @Volatile
    var canvasZoom: Float = 1f

    @Volatile
    var activeTool: EditorToolId = EditorToolId.NONE

    private data class PixelSampleRequest(
        val normX: Float,
        val normY: Float,
        val callback: (Int) -> Unit
    )

    @Volatile
    private var pendingSampleRequest: PixelSampleRequest? = null
    private val samplePixelBuf: ByteBuffer = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder())

    private var viewportWidth = 1080
    private var viewportHeight = 1920

    // Programs
    private var program2d = 0
    private var programOes = 0
    private var bgProgram = 0
    private var cardProgram = 0

    // Subdivision grid mesh (12x12) for corner-pin & 3D perspective warping
    private val gridDivs = 12
    private var gridIndexCount = 0
    private val gridVao = IntArray(1)
    private val gridVbo = IntArray(1)
    private val gridEbo = IntArray(1)

    // Fullscreen / card quad
    private val bgVao = IntArray(1)
    private val bgVbo = IntArray(1)

    // Offscreen FBO for BlendMode backdrop sampling & PreviewScale
    private val fbo = IntArray(1)
    private val fboTex = IntArray(1)
    private var fboWidth = 0
    private var fboHeight = 0

    // Dedicated scratch FBO for Drawing layer (so BrushStyle.ERASER subtracts only strokes, never backdrop)
    private val drawFbo = IntArray(1)
    private val drawFboTex = IntArray(1)
    private var drawFboWidth = 0
    private var drawFboHeight = 0

    // Fallback 1x1 white & cached mask textures
    private val whiteTex = IntArray(1)
    private val eraserTextures = HashMap<String, Int>()
    private val eraserFingerprints = HashMap<String, Int>()
    private val mosaicBrushTextures = HashMap<String, Int>()
    private val mosaicBrushFingerprints = HashMap<String, Int>()

    // Sub-engines
    val splineEngine = SplineDrawingEngine()
    val textEngine = VectorTextAtlasEngine(context)
    val tiledPhotoEngine = TiledPhotoEngine(context)

    // Pre-allocated matrices (zero allocation per frame)
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val hslUniformArray = FloatArray(24) // 8 * vec3

    // Uniform locations cache for 2D & OES programs
    private class LayerUniforms(program: Int) {
        val uMVPMatrix = GLES32.glGetUniformLocation(program, "uMVPMatrix")
        val uCropRect = GLES32.glGetUniformLocation(program, "uCropRect")
        val uCornerTL = GLES32.glGetUniformLocation(program, "uCornerTL")
        val uCornerTR = GLES32.glGetUniformLocation(program, "uCornerTR")
        val uCornerBL = GLES32.glGetUniformLocation(program, "uCornerBL")
        val uCornerBR = GLES32.glGetUniformLocation(program, "uCornerBR")
        val uFlipX = GLES32.glGetUniformLocation(program, "uFlipX")
        val uFlipY = GLES32.glGetUniformLocation(program, "uFlipY")
        val uAspect = GLES32.glGetUniformLocation(program, "uAspect")

        val uTexture = GLES32.glGetUniformLocation(program, "uTexture")
        val uExternalTex = GLES32.glGetUniformLocation(program, "uExternalTex")
        val uOverlayTex = GLES32.glGetUniformLocation(program, "uOverlayTex")
        val uEraserMaskTex = GLES32.glGetUniformLocation(program, "uEraserMaskTex")
        val uBackdropTex = GLES32.glGetUniformLocation(program, "uBackdropTex")
        val uMosaicBrushMaskTex = GLES32.glGetUniformLocation(program, "uMosaicBrushMaskTex")
        val uResolution = GLES32.glGetUniformLocation(program, "uResolution")

        val uGsEnabled = GLES32.glGetUniformLocation(program, "uGsEnabled")
        val uGsKeyColor = GLES32.glGetUniformLocation(program, "uGsKeyColor")
        val uGsHasSecondary = GLES32.glGetUniformLocation(program, "uGsHasSecondary")
        val uGsSecondaryColor = GLES32.glGetUniformLocation(program, "uGsSecondaryColor")
        val uGsTolerance = GLES32.glGetUniformLocation(program, "uGsTolerance")
        val uGsFeather = GLES32.glGetUniformLocation(program, "uGsFeather")
        val uGsChoke = GLES32.glGetUniformLocation(program, "uGsChoke")
        val uGsDeSpill = GLES32.glGetUniformLocation(program, "uGsDeSpill")
        val uGsColorMatch = GLES32.glGetUniformLocation(program, "uGsColorMatch")
        val uGsPreviewMode = GLES32.glGetUniformLocation(program, "uGsPreviewMode")

        val uOpacity = GLES32.glGetUniformLocation(program, "uOpacity")
        val uExposure = GLES32.glGetUniformLocation(program, "uExposure")
        val uSaturation = GLES32.glGetUniformLocation(program, "uSaturation")
        val uShadow = GLES32.glGetUniformLocation(program, "uShadow")
        val uSharpen = GLES32.glGetUniformLocation(program, "uSharpen")
        val uHue = GLES32.glGetUniformLocation(program, "uHue")
        val uHslAdjust = GLES32.glGetUniformLocation(program, "uHslAdjust")

        val uMaskType = GLES32.glGetUniformLocation(program, "uMaskType")
        val uMaskRect = GLES32.glGetUniformLocation(program, "uMaskRect")
        val uMaskRotRad = GLES32.glGetUniformLocation(program, "uMaskRotRad")
        val uMaskFeather = GLES32.glGetUniformLocation(program, "uMaskFeather")
        val uMaskCorner = GLES32.glGetUniformLocation(program, "uMaskCorner")
        val uMaskInvert = GLES32.glGetUniformLocation(program, "uMaskInvert")

        val uMosaicEnabled = GLES32.glGetUniformLocation(program, "uMosaicEnabled")
        val uMosaicStyle = GLES32.glGetUniformLocation(program, "uMosaicStyle")
        val uMosaicShape = GLES32.glGetUniformLocation(program, "uMosaicShape")
        val uMosaicRect = GLES32.glGetUniformLocation(program, "uMosaicRect")
        val uMosaicRotRad = GLES32.glGetUniformLocation(program, "uMosaicRotRad")
        val uMosaicIntensity = GLES32.glGetUniformLocation(program, "uMosaicIntensity")
        val uMosaicOpacity = GLES32.glGetUniformLocation(program, "uMosaicOpacity")
        val uMosaicBrushMode = GLES32.glGetUniformLocation(program, "uMosaicBrushMode")

        val uTexOverlayEnabled = GLES32.glGetUniformLocation(program, "uTexOverlayEnabled")
        val uTexOverlayTransform = GLES32.glGetUniformLocation(program, "uTexOverlayTransform")
        val uTexOverlayOpacity = GLES32.glGetUniformLocation(program, "uTexOverlayOpacity")

        val uEraserEnabled = GLES32.glGetUniformLocation(program, "uEraserEnabled")
        val uBlendMode = GLES32.glGetUniformLocation(program, "uBlendMode")
        val uBlendInvert = GLES32.glGetUniformLocation(program, "uBlendInvert")

        val uEffOutlineEnabled = GLES32.glGetUniformLocation(program, "uEffOutlineEnabled")
        val uEffOutlineColor = GLES32.glGetUniformLocation(program, "uEffOutlineColor")
        val uEffOutlineWidth = GLES32.glGetUniformLocation(program, "uEffOutlineWidth")
        val uEffGlowEnabled = GLES32.glGetUniformLocation(program, "uEffGlowEnabled")
        val uEffGlowColor = GLES32.glGetUniformLocation(program, "uEffGlowColor")
        val uEffGlowSpread = GLES32.glGetUniformLocation(program, "uEffGlowSpread")
        val uEffObliqueEnabled = GLES32.glGetUniformLocation(program, "uEffObliqueEnabled")
        val uEffObliqueColor = GLES32.glGetUniformLocation(program, "uEffObliqueColor")
        val uEffObliqueOffset = GLES32.glGetUniformLocation(program, "uEffObliqueOffset")
    }

    private var uniforms2d: LayerUniforms? = null
    private var uniformsOes: LayerUniforms? = null

    fun requestPixelSample(normX: Float, normY: Float, onResult: (Int) -> Unit) {
        pendingSampleRequest = PixelSampleRequest(normX.coerceIn(0f, 1f), normY.coerceIn(0f, 1f), onResult)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        initGlResources()
        onSurfaceReady()
    }

    fun initGlResources() {
        GLES32.glClearColor(0.05f, 0.06f, 0.09f, 1f)
        GLES32.glEnable(GLES32.GL_BLEND)
        GLES32.glBlendFunc(GLES32.GL_ONE, GLES32.GL_ONE_MINUS_SRC_ALPHA)

        program2d = GlShaderUtils.createProgram(GlShaderSources.LAYER_VERTEX_SHADER, GlShaderSources.LAYER_FRAGMENT_2D)
        programOes = GlShaderUtils.createProgram(GlShaderSources.LAYER_VERTEX_SHADER, GlShaderSources.LAYER_FRAGMENT_OES)
        bgProgram = GlShaderUtils.createProgram(GlShaderSources.BACKGROUND_VERTEX_SHADER, GlShaderSources.BACKGROUND_FRAGMENT_SHADER)
        cardProgram = GlShaderUtils.createProgram(GlShaderSources.ROUNDED_CARD_VERTEX_SHADER, GlShaderSources.ROUNDED_CARD_FRAGMENT_SHADER)

        uniforms2d = LayerUniforms(program2d)
        uniformsOes = LayerUniforms(programOes)

        createSubdivisionMesh()
        createBackgroundQuad()
        createWhiteFallbackTexture()

        splineEngine.initGl()
        textEngine.initGl()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES32.glViewport(0, 0, viewportWidth, viewportHeight)
        ensureOffscreenFbo(viewportWidth, viewportHeight)
        ensureDrawFbo(viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        renderScene(viewportWidth, viewportHeight, targetFbo = 0)
        pendingSampleRequest?.let { req ->
            pendingSampleRequest = null
            val px = (req.normX * (viewportWidth - 1)).toInt().coerceIn(0, viewportWidth - 1)
            val py = ((1f - req.normY) * (viewportHeight - 1)).toInt().coerceIn(0, viewportHeight - 1)
            samplePixelBuf.clear()
            GLES32.glReadPixels(px, py, 1, 1, GLES32.GL_RGBA, GLES32.GL_UNSIGNED_BYTE, samplePixelBuf)
            samplePixelBuf.rewind()
            val r = samplePixelBuf.get().toInt() and 0xFF
            val g = samplePixelBuf.get().toInt() and 0xFF
            val b = samplePixelBuf.get().toInt() and 0xFF
            val a = samplePixelBuf.get().toInt() and 0xFF
            req.callback(Color.argb(a, r, g, b))
        }
        onFrameRendered()
    }

    fun renderScene(targetWidth: Int, targetHeight: Int, targetFbo: Int) {
        val scaleW = (targetWidth * previewScale.factor).toInt().coerceAtLeast(64)
        val scaleH = (targetHeight * previewScale.factor).toInt().coerceAtLeast(64)
        if (targetFbo == 0 && (fboWidth != scaleW || fboHeight != scaleH)) {
            ensureOffscreenFbo(scaleW, scaleH)
        }
        if (drawFboWidth != targetWidth || drawFboHeight != targetHeight) {
            ensureDrawFbo(targetWidth, targetHeight)
        }

        GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, targetFbo)
        GLES32.glViewport(0, 0, targetWidth, targetHeight)
        GLES32.glClearColor(0.05f, 0.06f, 0.09f, 1f)
        GLES32.glClear(GLES32.GL_COLOR_BUFFER_BIT or GLES32.GL_DEPTH_BUFFER_BIT)

        val proj = project ?: return
        val viewAspect = targetWidth.toFloat() / targetHeight.toFloat()

        // GPU Perspective Projection (Matrix.perspectiveM)
        Matrix.perspectiveM(projectionMatrix, 0, 45f, viewAspect, 0.1f, 50f)
        val camDist = 2.4142135f / (canvasZoom.coerceIn(0.25f, 8f) * proj.canvasZoom.coerceIn(0.25f, 8f))
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, camDist, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        // Draw canvas background quad (force checkerboard when Eraser tool is inspecting alpha)
        val canvasAspect = proj.aspectRatio.ratio ?: viewAspect
        drawBackground(proj, canvasAspect, forceCheckerboard = activeTool == EditorToolId.ERASER)

        // Render active visible layers sorted bottom-to-top
        val timeMs = currentTimeMs
        val activeLayers = proj.layers.asReversed().filter { layer ->
            layer.visible && timeMs >= layer.startMs && timeMs <= (layer.startMs + layer.durationMs)
        }

        for (layer in activeLayers) {
            if (layer.type == LayerType.AUDIO) continue

            // If blend mode is non-normal, snapshot current framebuffer into backdrop texture
            if (layer.blend.mode != BlendModeType.NORMAL && targetFbo == 0 && fboTex[0] != 0) {
                GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, fboTex[0])
                GLES32.glCopyTexSubImage2D(GLES32.GL_TEXTURE_2D, 0, 0, 0, 0, 0, fboWidth, fboHeight)
            }

            computeLayerMvp(layer, timeMs, canvasAspect)

            // Solid backdrop behind layer for BlendMode "Background" toggle
            if (layer.blend.solidBackgroundEnabled) {
                val bgSpec = ColorSpec(
                    mode = ColorFillMode.SOLID,
                    primaryColorArgb = layer.blend.solidBackgroundColorArgb,
                    opacity = layer.blend.opacity * layer.adjust.opacity
                )
                drawRoundedCard(canvasAspect, 1f, 0f, bgSpec, mvpMatrix)
            }

            when (layer.type) {
                LayerType.VIDEO -> {
                    if (layer.effects.backgroundEnabled) {
                        val pad = (layer.effects.backgroundSize / 200f).coerceIn(0.02f, 0.35f)
                        val r = if (layer.effects.backgroundType == 1) (layer.effects.backgroundCornerRadius / 120f) else 0.02f
                        drawRoundedCard(canvasAspect + pad, 1f + pad, r, layer.effects.backgroundColor, mvpMatrix)
                    }
                    val oesTex = externalTextureLookup(layer.id)
                    if (oesTex != 0) {
                        drawSubdivisionLayer(
                            layer = layer,
                            texId = oesTex,
                            isOes = true,
                            aspect = canvasAspect,
                            cropRectOverride = null,
                            targetWidth = targetWidth,
                            targetHeight = targetHeight
                        )
                    }
                }
                LayerType.PHOTO -> {
                    val uri = layer.mediaUri
                    if (uri != null) {
                        val photoAspect = tiledPhotoEngine.getAspectRatio(uri)
                        if (layer.effects.backgroundEnabled) {
                            val pad = (layer.effects.backgroundSize / 200f).coerceIn(0.02f, 0.35f)
                            val r = if (layer.effects.backgroundType == 1) (layer.effects.backgroundCornerRadius / 120f) else 0.02f
                            drawRoundedCard(photoAspect + pad, 1f + pad, r, layer.effects.backgroundColor, mvpMatrix)
                        }
                        val tiles = tiledPhotoEngine.getVisibleTiles(uri, canvasZoom * layer.transform.scaleX)
                        for (tile in tiles) {
                            drawSubdivisionLayer(
                                layer = layer,
                                texId = tile.textureId,
                                isOes = false,
                                aspect = photoAspect,
                                cropRectOverride = floatArrayOf(
                                    tile.normLeft, tile.normTop, tile.normRight, tile.normBottom
                                ),
                                targetWidth = targetWidth,
                                targetHeight = targetHeight
                            )
                        }
                    }
                }
                LayerType.TEXT -> {
                    val textCfg = layer.textConfig
                    if (textCfg != null) {
                        if (layer.effects.backgroundEnabled) {
                            val (hw, hh) = textEngine.measureTextBoxHalfSize(textCfg)
                            val pad = (layer.effects.backgroundSize / 160f).coerceIn(0.04f, 0.45f)
                            val cardW = hw + pad * if (layer.effects.backgroundType == 2) 1.8f else 1.0f
                            val cardH = hh + pad * 0.7f
                            val radius = if (layer.effects.backgroundType == 1) {
                                (layer.effects.backgroundCornerRadius / 120f).coerceIn(0f, minOf(cardW, cardH))
                            } else 0.02f
                            drawRoundedCard(cardW, cardH, radius, layer.effects.backgroundColor, mvpMatrix)
                        }
                        textEngine.drawTextLayer(textCfg, layer.effects, mvpMatrix, layer.adjust.opacity * layer.blend.opacity)
                    }
                }
                LayerType.DRAWING -> {
                    if (layer.drawingStrokes.isNotEmpty()) {
                        if (drawFbo[0] != 0) {
                            // Isolate drawing + eraser strokes inside transparent scratch FBO, then composite over targetFbo
                            GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, drawFbo[0])
                            GLES32.glViewport(0, 0, drawFboWidth, drawFboHeight)
                            GLES32.glClearColor(0f, 0f, 0f, 0f)
                            GLES32.glClear(GLES32.GL_COLOR_BUFFER_BIT)
                            splineEngine.drawStrokes(layer.drawingStrokes, mvpMatrix, canvasZoom)

                            GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, targetFbo)
                            GLES32.glViewport(0, 0, targetWidth, targetHeight)
                            drawTextureQuadFullscreen(drawFboTex[0], layer.adjust.opacity * layer.blend.opacity)
                        } else {
                            splineEngine.drawStrokes(layer.drawingStrokes, mvpMatrix, canvasZoom)
                        }
                    }
                }
                LayerType.AUDIO -> Unit
            }
        }
    }

    private fun computeLayerMvp(layer: StudioLayer, timeMs: Long, canvasAspect: Float) {
        val (ox, oy, sx, sy, rot, _) = interpolateKeyframes(layer, timeMs)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, ox * canvasAspect, -oy, 0f)
        // Apply 3D rotations (ThreeDService) & 2D Z rotation
        Matrix.rotateM(modelMatrix, 0, layer.threeD.yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, layer.threeD.pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, -(rot + layer.threeD.rollDeg + layer.crop.fineAngleDeg), 0f, 0f, 1f)
        val totalScale = layer.threeD.zoomScale
        Matrix.scaleM(modelMatrix, 0, sx * totalScale, sy * totalScale, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    }

    private fun interpolateKeyframes(
        layer: StudioLayer,
        timeMs: Long
    ): KeyframeSample {
        val kfs = layer.keyframes
        if (kfs.isEmpty()) {
            val t = layer.transform
            return KeyframeSample(t.offsetX, t.offsetY, t.scaleX, t.scaleY, t.rotationDeg, layer.adjust.opacity)
        }
        val sorted = kfs.sortedBy { it.timeMs }
        if (timeMs <= sorted.first().timeMs) {
            val k = sorted.first()
            return KeyframeSample(k.offsetX, k.offsetY, k.scaleX, k.scaleY, k.rotationDeg, k.opacity)
        }
        if (timeMs >= sorted.last().timeMs) {
            val k = sorted.last()
            return KeyframeSample(k.offsetX, k.offsetY, k.scaleX, k.scaleY, k.rotationDeg, k.opacity)
        }
        for (i in 0 until sorted.lastIndex) {
            val a: LayerKeyframe = sorted[i]
            val b: LayerKeyframe = sorted[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val rawT = (timeMs - a.timeMs) / span
                val e = b.easing.evaluate(rawT)
                return KeyframeSample(
                    offsetX = a.offsetX + (b.offsetX - a.offsetX) * e,
                    offsetY = a.offsetY + (b.offsetY - a.offsetY) * e,
                    scaleX = a.scaleX + (b.scaleX - a.scaleX) * e,
                    scaleY = a.scaleY + (b.scaleY - a.scaleY) * e,
                    rotationDeg = a.rotationDeg + (b.rotationDeg - a.rotationDeg) * e,
                    opacity = (a.opacity + (b.opacity - a.opacity) * e).coerceIn(0f, 1f)
                )
            }
        }
        val t = layer.transform
        return KeyframeSample(t.offsetX, t.offsetY, t.scaleX, t.scaleY, t.rotationDeg, layer.adjust.opacity)
    }

    private data class KeyframeSample(
        val offsetX: Float,
        val offsetY: Float,
        val scaleX: Float,
        val scaleY: Float,
        val rotationDeg: Float,
        val opacity: Float
    )

    private fun drawSubdivisionLayer(
        layer: StudioLayer,
        texId: Int,
        isOes: Boolean,
        aspect: Float,
        cropRectOverride: FloatArray?,
        targetWidth: Int,
        targetHeight: Int
    ) {
        val prog = if (isOes) programOes else program2d
        val u = (if (isOes) uniformsOes else uniforms2d) ?: return
        GLES32.glUseProgram(prog)

        GLES32.glUniformMatrix4fv(u.uMVPMatrix, 1, false, mvpMatrix, 0)
        val c = layer.crop
        if (cropRectOverride != null) {
            GLES32.glUniform4f(
                u.uCropRect,
                cropRectOverride[0], cropRectOverride[1], cropRectOverride[2], cropRectOverride[3]
            )
        } else {
            GLES32.glUniform4f(u.uCropRect, c.left, c.top, c.right, c.bottom)
        }

        val p = layer.perspective
        GLES32.glUniform2f(u.uCornerTL, p.topLeftX, p.topLeftY)
        GLES32.glUniform2f(u.uCornerTR, p.topRightX, p.topRightY)
        GLES32.glUniform2f(u.uCornerBL, p.bottomLeftX, p.bottomLeftY)
        GLES32.glUniform2f(u.uCornerBR, p.bottomRightX, p.bottomRightY)
        GLES32.glUniform1f(u.uFlipX, if (layer.transform.flipHorizontal) 1f else 0f)
        GLES32.glUniform1f(u.uFlipY, if (layer.transform.flipVertical) 1f else 0f)
        GLES32.glUniform1f(u.uAspect, aspect)
        GLES32.glUniform2f(u.uResolution, targetWidth.toFloat(), targetHeight.toFloat())

        // Bind primary texture
        GLES32.glActiveTexture(GLES32.GL_TEXTURE0)
        if (isOes) {
            GLES32.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, texId)
            GLES32.glUniform1i(u.uExternalTex, 0)
        } else {
            GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texId)
            GLES32.glUniform1i(u.uTexture, 0)
        }

        // Bind texture overlay (TextureTab)
        val ov = layer.textureOverlay
        val ovTex = if (ov.enabled && ov.imageUri != null) tiledPhotoEngine.loadSimpleTexture(ov.imageUri) else whiteTex[0]
        GLES32.glActiveTexture(GLES32.GL_TEXTURE1)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, ovTex)
        GLES32.glUniform1i(u.uOverlayTex, 1)
        GLES32.glUniform1i(u.uTexOverlayEnabled, if (ov.enabled && ovTex != whiteTex[0]) 1 else 0)
        GLES32.glUniform4f(
            u.uTexOverlayTransform,
            ov.zoom, ov.moveX, ov.moveY, (ov.rotateDeg * PI / 180.0).toFloat()
        )
        GLES32.glUniform1f(u.uTexOverlayOpacity, ov.opacity)

        // Bind eraser mask texture
        val hasEraser = layer.eraserMask.strokes.isNotEmpty() || layer.eraserMask.inverted
        val erTex = if (hasEraser) getOrBuildEraserMaskTexture(layer) else whiteTex[0]
        GLES32.glActiveTexture(GLES32.GL_TEXTURE2)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, erTex)
        GLES32.glUniform1i(u.uEraserMaskTex, 2)
        GLES32.glUniform1i(u.uEraserEnabled, if (hasEraser) 1 else 0)

        // Bind backdrop texture for BlendMode
        GLES32.glActiveTexture(GLES32.GL_TEXTURE3)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, if (fboTex[0] != 0) fboTex[0] else whiteTex[0])
        GLES32.glUniform1i(u.uBackdropTex, 3)

        // Bind Mosaic Brush mask texture
        val hasMosaicBrush = layer.mosaic.enabled && layer.mosaic.isBrushMode && layer.mosaic.brushStrokes.isNotEmpty()
        val mosaicBrushTex = if (hasMosaicBrush) getOrBuildMosaicBrushMaskTexture(layer) else whiteTex[0]
        GLES32.glActiveTexture(GLES32.GL_TEXTURE4)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, mosaicBrushTex)
        GLES32.glUniform1i(u.uMosaicBrushMaskTex, 4)
        GLES32.glUniform1i(u.uMosaicBrushMode, if (layer.mosaic.isBrushMode) 1 else 0)

        // Green screen uniforms
        val gs = layer.greenScreen
        GLES32.glUniform1i(u.uGsEnabled, if (gs.enabled) 1 else 0)
        GLES32.glUniform3f(
            u.uGsKeyColor,
            Color.red(gs.keyColorArgb) / 255f,
            Color.green(gs.keyColorArgb) / 255f,
            Color.blue(gs.keyColorArgb) / 255f
        )
        val sec = gs.secondaryKeyColorArgb
        GLES32.glUniform1i(u.uGsHasSecondary, if (sec != null) 1 else 0)
        if (sec != null) {
            GLES32.glUniform3f(
                u.uGsSecondaryColor,
                Color.red(sec) / 255f,
                Color.green(sec) / 255f,
                Color.blue(sec) / 255f
            )
        }
        GLES32.glUniform1f(u.uGsTolerance, gs.tolerance)
        GLES32.glUniform1f(u.uGsFeather, gs.edgeFeather)
        GLES32.glUniform1f(u.uGsChoke, gs.edgeChoke)
        GLES32.glUniform1f(u.uGsDeSpill, gs.deSpill)
        GLES32.glUniform1f(u.uGsColorMatch, gs.colorMatch)
        GLES32.glUniform1i(u.uGsPreviewMode, gs.previewMode.ordinal)

        // Adjustments + 8-channel HSL
        val adj = layer.adjust
        GLES32.glUniform1f(u.uOpacity, adj.opacity * layer.blend.opacity)
        GLES32.glUniform1f(u.uExposure, adj.exposure)
        GLES32.glUniform1f(u.uSaturation, adj.saturation)
        GLES32.glUniform1f(u.uShadow, adj.shadow)
        GLES32.glUniform1f(u.uSharpen, adj.sharpen)
        GLES32.glUniform1f(u.uHue, adj.hue)
        for (i in 0 until 8) {
            val ch = adj.hslChannels.getOrNull(i)
            hslUniformArray[i * 3] = ch?.hue ?: 0f
            hslUniformArray[i * 3 + 1] = ch?.saturation ?: 0f
            hslUniformArray[i * 3 + 2] = ch?.lightness ?: 0f
        }
        GLES32.glUniform3fv(u.uHslAdjust, 8, hslUniformArray, 0)

        // Masking
        val mk = layer.mask
        GLES32.glUniform1i(u.uMaskType, mk.type.glIndex)
        GLES32.glUniform4f(u.uMaskRect, mk.centerX, mk.centerY, mk.width, mk.height)
        GLES32.glUniform1f(u.uMaskRotRad, (mk.rotationDeg * PI / 180.0).toFloat())
        GLES32.glUniform1f(u.uMaskFeather, mk.feather)
        GLES32.glUniform1f(u.uMaskCorner, mk.cornerRadius)
        GLES32.glUniform1i(u.uMaskInvert, if (mk.inverted) 1 else 0)

        // Mosaic
        val mo = layer.mosaic
        GLES32.glUniform1i(u.uMosaicEnabled, if (mo.enabled) 1 else 0)
        GLES32.glUniform1i(u.uMosaicStyle, mo.style.glIndex)
        GLES32.glUniform1i(u.uMosaicShape, mo.shape.ordinal)
        GLES32.glUniform4f(u.uMosaicRect, mo.centerX, mo.centerY, mo.width, mo.height)
        GLES32.glUniform1f(u.uMosaicRotRad, (mo.rotationDeg * PI / 180.0).toFloat())
        GLES32.glUniform1f(u.uMosaicIntensity, mo.intensity)
        GLES32.glUniform1f(u.uMosaicOpacity, mo.opacity)

        // Blend
        GLES32.glUniform1i(u.uBlendMode, layer.blend.mode.glIndex)
        GLES32.glUniform1i(u.uBlendInvert, if (layer.blend.invertMask) 1 else 0)

        // Layer edge effects (Outline, Glow, Oblique)
        val ef = layer.effects
        GLES32.glUniform1i(u.uEffOutlineEnabled, if (ef.outlineEnabled) 1 else 0)
        val olc = ef.outlineColor.primaryColorArgb
        GLES32.glUniform4f(
            u.uEffOutlineColor,
            Color.red(olc) / 255f, Color.green(olc) / 255f, Color.blue(olc) / 255f, ef.outlineColor.opacity
        )
        GLES32.glUniform1f(u.uEffOutlineWidth, ef.outlineWeight)

        GLES32.glUniform1i(u.uEffGlowEnabled, if (ef.glowEnabled) 1 else 0)
        val glc = ef.glowColor.primaryColorArgb
        GLES32.glUniform4f(
            u.uEffGlowColor,
            Color.red(glc) / 255f, Color.green(glc) / 255f, Color.blue(glc) / 255f, ef.glowColor.opacity
        )
        GLES32.glUniform1f(u.uEffGlowSpread, ef.glowSpread)

        GLES32.glUniform1i(u.uEffObliqueEnabled, if (ef.obliqueEnabled) 1 else 0)
        val obc = ef.obliqueColor.primaryColorArgb
        GLES32.glUniform4f(
            u.uEffObliqueColor,
            Color.red(obc) / 255f, Color.green(obc) / 255f, Color.blue(obc) / 255f, ef.obliqueColor.opacity
        )
        val obRad = Math.toRadians(ef.obliqueAngleDeg.toDouble())
        val obMag = (ef.obliqueDepth * 0.0045f).coerceIn(0f, 0.12f)
        GLES32.glUniform2f(u.uEffObliqueOffset, (cos(obRad) * obMag).toFloat(), (sin(obRad) * obMag).toFloat())

        GLES32.glBindVertexArray(gridVao[0])
        GLES32.glDrawElements(GLES32.GL_TRIANGLES, gridIndexCount, GLES32.GL_UNSIGNED_SHORT, 0)
        GLES32.glBindVertexArray(0)
    }

    private fun drawRoundedCard(
        halfW: Float,
        halfH: Float,
        cornerRadius: Float,
        colorSpec: ColorSpec,
        mvp: FloatArray
    ) {
        if (cardProgram == 0) return
        GLES32.glUseProgram(cardProgram)
        GLES32.glUniformMatrix4fv(GLES32.glGetUniformLocation(cardProgram, "uMVPMatrix"), 1, false, mvp, 0)
        GLES32.glUniform2f(GLES32.glGetUniformLocation(cardProgram, "uHalfSize"), halfW, halfH)
        GLES32.glUniform1f(GLES32.glGetUniformLocation(cardProgram, "uCornerRadius"), cornerRadius)
        val c1 = colorSpec.primaryColorArgb
        val c2 = colorSpec.secondaryColorArgb
        GLES32.glUniform4f(
            GLES32.glGetUniformLocation(cardProgram, "uColorA"),
            Color.red(c1) / 255f, Color.green(c1) / 255f, Color.blue(c1) / 255f, colorSpec.opacity
        )
        GLES32.glUniform4f(
            GLES32.glGetUniformLocation(cardProgram, "uColorB"),
            Color.red(c2) / 255f, Color.green(c2) / 255f, Color.blue(c2) / 255f, colorSpec.opacity
        )
        GLES32.glUniform1i(
            GLES32.glGetUniformLocation(cardProgram, "uIsGradient"),
            if (colorSpec.mode == ColorFillMode.GRADIENT) 1 else 0
        )
        GLES32.glBindVertexArray(bgVao[0])
        GLES32.glDrawArrays(GLES32.GL_TRIANGLE_STRIP, 0, 4)
        GLES32.glBindVertexArray(0)
    }

    private fun drawTextureQuadFullscreen(texId: Int, opacity: Float) {
        if (bgProgram == 0) return
        GLES32.glUseProgram(bgProgram)
        GLES32.glUniformMatrix4fv(GLES32.glGetUniformLocation(bgProgram, "uMVPMatrix"), 1, false, identityMatrix, 0)
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uBgType"), 5) // sample texture directly
        GLES32.glUniform1f(GLES32.glGetUniformLocation(bgProgram, "uBlurLevel"), 0f)
        GLES32.glActiveTexture(GLES32.GL_TEXTURE0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texId)
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uBgImageTex"), 0)
        // Image shader reads vUv.y inverted (1.0 - vUv.y), flip identity Y scale so FBO renders upright
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.scaleM(modelMatrix, 0, 1f, -1f, 1f)
        GLES32.glUniformMatrix4fv(GLES32.glGetUniformLocation(bgProgram, "uMVPMatrix"), 1, false, modelMatrix, 0)
        GLES32.glBindVertexArray(bgVao[0])
        GLES32.glDrawArrays(GLES32.GL_TRIANGLE_STRIP, 0, 4)
        GLES32.glBindVertexArray(0)
    }

    private fun drawBackground(project: StudioProject, canvasAspect: Float, forceCheckerboard: Boolean) {
        if (bgProgram == 0) return
        GLES32.glUseProgram(bgProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.scaleM(modelMatrix, 0, canvasAspect, 1f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES32.glUniformMatrix4fv(GLES32.glGetUniformLocation(bgProgram, "uMVPMatrix"), 1, false, mvpMatrix, 0)
        val bg = project.background
        val bgType = if (forceCheckerboard) CanvasBackgroundType.NONE else bg.type
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uBgType"), bgType.ordinal)
        val c1 = bg.primaryColorArgb
        val c2 = bg.secondaryColorArgb
        GLES32.glUniform4f(
            GLES32.glGetUniformLocation(bgProgram, "uColorA"),
            Color.red(c1) / 255f, Color.green(c1) / 255f, Color.blue(c1) / 255f, Color.alpha(c1) / 255f
        )
        GLES32.glUniform4f(
            GLES32.glGetUniformLocation(bgProgram, "uColorB"),
            Color.red(c2) / 255f, Color.green(c2) / 255f, Color.blue(c2) / 255f, Color.alpha(c2) / 255f
        )
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uPatternIndex"), bg.patternIndex)
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uTextureIndex"), bg.textureIndex)
        GLES32.glUniform1f(GLES32.glGetUniformLocation(bgProgram, "uBlurLevel"), bg.blurLevel)

        val bgTex = if (bgType == CanvasBackgroundType.IMAGE && bg.imageUri != null) {
            tiledPhotoEngine.loadSimpleTexture(bg.imageUri)
        } else whiteTex[0]
        GLES32.glActiveTexture(GLES32.GL_TEXTURE0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, bgTex)
        GLES32.glUniform1i(GLES32.glGetUniformLocation(bgProgram, "uBgImageTex"), 0)

        GLES32.glBindVertexArray(bgVao[0])
        GLES32.glDrawArrays(GLES32.GL_TRIANGLE_STRIP, 0, 4)
        GLES32.glBindVertexArray(0)
    }

    private fun getOrBuildEraserMaskTexture(layer: StudioLayer): Int {
        val fp = layer.eraserMask.hashCode()
        if (eraserFingerprints[layer.id] == fp) {
            eraserTextures[layer.id]?.let { return it }
        }
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (layer.eraserMask.inverted) Color.TRANSPARENT else Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (st in layer.eraserMask.strokes) {
            if (st.points.isEmpty()) continue
            val isDrawingWhite = if (layer.eraserMask.inverted) !st.isRestore else st.isRestore
            paint.color = if (isDrawingWhite) Color.WHITE else Color.TRANSPARENT
            paint.xfermode = if (isDrawingWhite) null else android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
            paint.strokeWidth = (st.size / 100f) * size * 0.22f
            paint.alpha = (st.opacity * 255f).toInt()
            if (st.points.size == 1) {
                val p = st.points[0]
                canvas.drawPoint(p.first * size, p.second * size, paint)
            } else {
                for (i in 0 until st.points.lastIndex) {
                    val p1 = st.points[i]
                    val p2 = st.points[i + 1]
                    canvas.drawLine(p1.first * size, p1.second * size, p2.first * size, p2.second * size, paint)
                }
            }
        }
        val texId = eraserTextures[layer.id] ?: IntArray(1).also {
            GLES32.glGenTextures(1, it, 0)
            eraserTextures[layer.id] = it[0]
        }[0]
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texId)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        eraserFingerprints[layer.id] = fp
        return texId
    }

    private fun getOrBuildMosaicBrushMaskTexture(layer: StudioLayer): Int {
        val fp = layer.mosaic.brushStrokes.hashCode()
        if (mosaicBrushFingerprints[layer.id] == fp) {
            mosaicBrushTextures[layer.id]?.let { return it }
        }
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.TRANSPARENT)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (st in layer.mosaic.brushStrokes) {
            if (st.points.isEmpty()) continue
            val isEraser = st.style == BrushStyle.ERASER
            paint.color = if (isEraser) Color.TRANSPARENT else Color.WHITE
            paint.xfermode = if (isEraser) android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR) else null
            paint.strokeWidth = (st.thickness / 30f).coerceIn(0.05f, 0.3f) * size
            paint.alpha = (st.opacity * 255f).toInt().coerceIn(20, 255)
            for (i in 0 until st.points.lastIndex) {
                val p1 = st.points[i]
                val p2 = st.points[i + 1]
                canvas.drawLine(p1.x * size, p1.y * size, p2.x * size, p2.y * size, paint)
            }
        }
        val texId = mosaicBrushTextures[layer.id] ?: IntArray(1).also {
            GLES32.glGenTextures(1, it, 0)
            mosaicBrushTextures[layer.id] = it[0]
        }[0]
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, texId)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)
        GLUtils.texImage2D(GLES32.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        mosaicBrushFingerprints[layer.id] = fp
        return texId
    }

    private fun createSubdivisionMesh() {
        val vertsPerSide = gridDivs + 1
        val verts = FloatArray(vertsPerSide * vertsPerSide * 2)
        var vi = 0
        for (y in 0..gridDivs) {
            for (x in 0..gridDivs) {
                verts[vi++] = x / gridDivs.toFloat()
                verts[vi++] = y / gridDivs.toFloat()
            }
        }
        val indices = ShortArray(gridDivs * gridDivs * 6)
        var ii = 0
        for (y in 0 until gridDivs) {
            for (x in 0 until gridDivs) {
                val tl = (y * vertsPerSide + x).toShort()
                val tr = (tl + 1).toShort()
                val bl = ((y + 1) * vertsPerSide + x).toShort()
                val br = (bl + 1).toShort()
                indices[ii++] = tl; indices[ii++] = bl; indices[ii++] = br
                indices[ii++] = tl; indices[ii++] = br; indices[ii++] = tr
            }
        }
        gridIndexCount = indices.size

        val vb = GlShaderUtils.allocateFloatBuffer(verts)
        val ib = GlShaderUtils.allocateShortBuffer(indices)

        GLES32.glGenVertexArrays(1, gridVao, 0)
        GLES32.glGenBuffers(1, gridVbo, 0)
        GLES32.glGenBuffers(1, gridEbo, 0)

        GLES32.glBindVertexArray(gridVao[0])
        GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, gridVbo[0])
        GLES32.glBufferData(GLES32.GL_ARRAY_BUFFER, verts.size * 4, vb, GLES32.GL_STATIC_DRAW)
        GLES32.glBindBuffer(GLES32.GL_ELEMENT_ARRAY_BUFFER, gridEbo[0])
        GLES32.glBufferData(GLES32.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, ib, GLES32.GL_STATIC_DRAW)
        GLES32.glEnableVertexAttribArray(0)
        GLES32.glVertexAttribPointer(0, 2, GLES32.GL_FLOAT, false, 8, 0)
        GLES32.glBindVertexArray(0)
    }

    private fun createBackgroundQuad() {
        val quad = floatArrayOf(-1f, 1f, -1f, -1f, 1f, 1f, 1f, -1f)
        val vb = GlShaderUtils.allocateFloatBuffer(quad)
        GLES32.glGenVertexArrays(1, bgVao, 0)
        GLES32.glGenBuffers(1, bgVbo, 0)
        GLES32.glBindVertexArray(bgVao[0])
        GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, bgVbo[0])
        GLES32.glBufferData(GLES32.GL_ARRAY_BUFFER, quad.size * 4, vb, GLES32.GL_STATIC_DRAW)
        GLES32.glEnableVertexAttribArray(0)
        GLES32.glVertexAttribPointer(0, 2, GLES32.GL_FLOAT, false, 8, 0)
        GLES32.glBindVertexArray(0)
    }

    private fun createWhiteFallbackTexture() {
        GLES32.glGenTextures(1, whiteTex, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, whiteTex[0])
        val px = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).apply {
            put(255.toByte()); put(255.toByte()); put(255.toByte()); put(255.toByte()); position(0)
        }
        GLES32.glTexImage2D(GLES32.GL_TEXTURE_2D, 0, GLES32.GL_RGBA, 1, 1, 0, GLES32.GL_RGBA, GLES32.GL_UNSIGNED_BYTE, px)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_NEAREST)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_NEAREST)
    }

    private fun ensureOffscreenFbo(w: Int, h: Int) {
        if (fbo[0] != 0) {
            GLES32.glDeleteFramebuffers(1, fbo, 0)
            GLES32.glDeleteTextures(1, fboTex, 0)
        }
        fboWidth = w
        fboHeight = h
        GLES32.glGenTextures(1, fboTex, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, fboTex[0])
        GLES32.glTexImage2D(GLES32.GL_TEXTURE_2D, 0, GLES32.GL_RGBA, w, h, 0, GLES32.GL_RGBA, GLES32.GL_UNSIGNED_BYTE, null)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)

        GLES32.glGenFramebuffers(1, fbo, 0)
        GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, fbo[0])
        GLES32.glFramebufferTexture2D(GLES32.GL_FRAMEBUFFER, GLES32.GL_COLOR_ATTACHMENT0, GLES32.GL_TEXTURE_2D, fboTex[0], 0)
        GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, 0)
    }

    private fun ensureDrawFbo(w: Int, h: Int) {
        if (drawFbo[0] != 0) {
            GLES32.glDeleteFramebuffers(1, drawFbo, 0)
            GLES32.glDeleteTextures(1, drawFboTex, 0)
        }
        drawFboWidth = w.coerceAtLeast(64)
        drawFboHeight = h.coerceAtLeast(64)
        GLES32.glGenTextures(1, drawFboTex, 0)
        GLES32.glBindTexture(GLES32.GL_TEXTURE_2D, drawFboTex[0])
        GLES32.glTexImage2D(GLES32.GL_TEXTURE_2D, 0, GLES32.GL_RGBA, drawFboWidth, drawFboHeight, 0, GLES32.GL_RGBA, GLES32.GL_UNSIGNED_BYTE, null)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MIN_FILTER, GLES32.GL_LINEAR)
        GLES32.glTexParameteri(GLES32.GL_TEXTURE_2D, GLES32.GL_TEXTURE_MAG_FILTER, GLES32.GL_LINEAR)

        GLES32.glGenFramebuffers(1, drawFbo, 0)
        GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, drawFbo[0])
        GLES32.glFramebufferTexture2D(GLES32.GL_FRAMEBUFFER, GLES32.GL_COLOR_ATTACHMENT0, GLES32.GL_TEXTURE_2D, drawFboTex[0], 0)
        GLES32.glBindFramebuffer(GLES32.GL_FRAMEBUFFER, 0)
    }

    fun release() {
        splineEngine.release()
        textEngine.release()
        tiledPhotoEngine.releaseAll()
        if (program2d != 0) GLES32.glDeleteProgram(program2d)
        if (programOes != 0) GLES32.glDeleteProgram(programOes)
        if (bgProgram != 0) GLES32.glDeleteProgram(bgProgram)
        if (cardProgram != 0) GLES32.glDeleteProgram(cardProgram)
        GLES32.glDeleteVertexArrays(1, gridVao, 0)
        GLES32.glDeleteBuffers(1, gridVbo, 0)
        GLES32.glDeleteBuffers(1, gridEbo, 0)
        GLES32.glDeleteVertexArrays(1, bgVao, 0)
        GLES32.glDeleteBuffers(1, bgVbo, 0)
        GLES32.glDeleteTextures(1, whiteTex, 0)
        eraserTextures.values.forEach { GLES32.glDeleteTextures(1, intArrayOf(it), 0) }
        eraserTextures.clear()
        mosaicBrushTextures.values.forEach { GLES32.glDeleteTextures(1, intArrayOf(it), 0) }
        mosaicBrushTextures.clear()
        if (fbo[0] != 0) {
            GLES32.glDeleteFramebuffers(1, fbo, 0)
            GLES32.glDeleteTextures(1, fboTex, 0)
        }
        if (drawFbo[0] != 0) {
            GLES32.glDeleteFramebuffers(1, drawFbo, 0)
            GLES32.glDeleteTextures(1, drawFboTex, 0)
        }
    }
}
