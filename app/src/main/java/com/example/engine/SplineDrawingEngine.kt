package com.example.engine

import android.graphics.Color
import android.opengl.GLES32
import com.example.model.BrushStyle
import com.example.model.DrawingStroke
import com.example.model.SplinePoint
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Smooth Drawing Engine:
 * Converts touch samples using real-time stabilizer + Catmull-Rom Splines
 * and tessellates directly into GL_TRIANGLE_STRIP vertex buffers on the GPU.
 * Zooming preserves mathematical sharpness without pixelation.
 */
class SplineDrawingEngine {

    private var program = 0
    private var uMvpLoc = -1
    private var uColorLoc = -1
    private var uHardnessLoc = -1
    private var uStyleLoc = -1

    private val vao = IntArray(1)
    private val vbo = IntArray(1)

    // Pre-allocated direct buffer (reused every frame - zero GC in onDrawFrame)
    private val maxVertices = 16_384
    private val strideFloats = 4 // x, y, edgeDist, progress
    private val vertexData = FloatArray(maxVertices * strideFloats)
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(maxVertices * strideFloats * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    fun initGl() {
        program = GlShaderUtils.createProgram(
            GlShaderSources.SPLINE_VERTEX_SHADER,
            GlShaderSources.SPLINE_FRAGMENT_SHADER
        )
        uMvpLoc = GLES32.glGetUniformLocation(program, "uMVPMatrix")
        uColorLoc = GLES32.glGetUniformLocation(program, "uColor")
        uHardnessLoc = GLES32.glGetUniformLocation(program, "uHardness")
        uStyleLoc = GLES32.glGetUniformLocation(program, "uStyle")

        GLES32.glGenVertexArrays(1, vao, 0)
        GLES32.glGenBuffers(1, vbo, 0)

        GLES32.glBindVertexArray(vao[0])
        GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, vbo[0])
        GLES32.glBufferData(
            GLES32.GL_ARRAY_BUFFER,
            maxVertices * strideFloats * 4,
            null,
            GLES32.GL_DYNAMIC_DRAW
        )
        val byteStride = strideFloats * 4
        GLES32.glEnableVertexAttribArray(0)
        GLES32.glVertexAttribPointer(0, 2, GLES32.GL_FLOAT, false, byteStride, 0)
        GLES32.glEnableVertexAttribArray(1)
        GLES32.glVertexAttribPointer(1, 1, GLES32.GL_FLOAT, false, byteStride, 8)
        GLES32.glEnableVertexAttribArray(2)
        GLES32.glVertexAttribPointer(2, 1, GLES32.GL_FLOAT, false, byteStride, 12)
        GLES32.glBindVertexArray(0)
    }

    fun drawStrokes(strokes: List<DrawingStroke>, mvpMatrix: FloatArray, zoomScale: Float) {
        if (program == 0 || strokes.isEmpty()) return
        GLES32.glUseProgram(program)
        GLES32.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES32.glBindVertexArray(vao[0])

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val vertexCount = buildCatmullRomTriangleStrip(stroke, zoomScale)
            if (vertexCount < 4) continue

            val a = Color.alpha(stroke.colorArgb) / 255f * stroke.opacity *
                if (stroke.style == BrushStyle.HIGHLIGHTER) 0.45f else 1f
            val r = Color.red(stroke.colorArgb) / 255f
            val g = Color.green(stroke.colorArgb) / 255f
            val b = Color.blue(stroke.colorArgb) / 255f

            if (stroke.style == BrushStyle.ERASER) {
                GLES32.glBlendFunc(GLES32.GL_ZERO, GLES32.GL_ONE_MINUS_SRC_ALPHA)
            } else {
                GLES32.glBlendFunc(GLES32.GL_ONE, GLES32.GL_ONE_MINUS_SRC_ALPHA)
            }

            GLES32.glUniform4f(uColorLoc, r, g, b, a)
            GLES32.glUniform1f(uHardnessLoc, stroke.hardness)
            GLES32.glUniform1i(uStyleLoc, stroke.style.ordinal)

            vertexBuffer.clear()
            vertexBuffer.put(vertexData, 0, vertexCount * strideFloats)
            vertexBuffer.position(0)

            GLES32.glBindBuffer(GLES32.GL_ARRAY_BUFFER, vbo[0])
            GLES32.glBufferSubData(GLES32.GL_ARRAY_BUFFER, 0, vertexCount * strideFloats * 4, vertexBuffer)
            GLES32.glDrawArrays(GLES32.GL_TRIANGLE_STRIP, 0, vertexCount)

            if (stroke.style == BrushStyle.ARROW && stroke.points.size >= 2) {
                val arrowVerts = buildArrowHeadTriangle(stroke)
                if (arrowVerts == 3) {
                    vertexBuffer.clear()
                    vertexBuffer.put(vertexData, 0, 3 * strideFloats)
                    vertexBuffer.position(0)
                    GLES32.glBufferSubData(GLES32.GL_ARRAY_BUFFER, 0, 3 * strideFloats * 4, vertexBuffer)
                    GLES32.glDrawArrays(GLES32.GL_TRIANGLES, 0, 3)
                }
            }
        }

        GLES32.glBlendFunc(GLES32.GL_ONE, GLES32.GL_ONE_MINUS_SRC_ALPHA)
        GLES32.glBindVertexArray(0)
    }

    private fun buildArrowHeadTriangle(stroke: DrawingStroke): Int {
        val raw = stroke.points
        if (raw.size < 2) return 0
        val tip = raw.last()
        val prev = raw[(raw.size - 2).coerceAtLeast(0)]
        var dx = tip.x - prev.x
        var dy = tip.y - prev.y
        val len = hypot(dx, dy)
        if (len < 1e-5f) {
            dx = 1f; dy = 0f
        } else {
            dx /= len; dy /= len
        }
        val nx = -dy
        val ny = dx
        val headLen = (stroke.thickness * 0.042f).coerceAtLeast(0.055f)
        val headHalfW = headLen * 0.62f

        val baseX = tip.x - dx * headLen * 0.35f
        val baseY = tip.y - dy * headLen * 0.35f
        val tipX = tip.x + dx * headLen * 0.65f
        val tipY = tip.y + dy * headLen * 0.65f

        val tri = floatArrayOf(
            tipX, tipY, 0f, 1f,
            baseX + nx * headHalfW, baseY + ny * headHalfW, 0.2f, 1f,
            baseX - nx * headHalfW, baseY - ny * headHalfW, -0.2f, 1f
        )
        tri.copyInto(vertexData)
        return 3
    }

    private fun buildCatmullRomTriangleStrip(stroke: DrawingStroke, zoomScale: Float): Int {
        val raw = stroke.points
        if (raw.size == 1) {
            val p = raw[0]
            val hw = stroke.thickness * 0.015f
            return writeSingleQuad(p.x, p.y, hw)
        }

        // Increase spline subdivisions dynamically when zoomed in so curves stay razor-sharp
        val subdivisions = (6 + (zoomScale * 3f).toInt()).coerceIn(6, 20)
        var outVerts = 0
        val baseHalfWidth = stroke.thickness * 0.012f
        val totalSegments = raw.size - 1

        var prevNx = 0f
        var prevNy = 1f

        for (seg in 0 until totalSegments) {
            val p0 = raw[(seg - 1).coerceAtLeast(0)]
            val p1 = raw[seg]
            val p2 = raw[seg + 1]
            val p3 = raw[(seg + 2).coerceAtMost(raw.lastIndex)]

            for (step in 0..subdivisions) {
                if (seg > 0 && step == 0) continue
                if (outVerts + 2 >= maxVertices) return outVerts

                val t = step.toFloat() / subdivisions
                val ptX = catmullRom(p0.x, p1.x, p2.x, p3.x, t)
                val ptY = catmullRom(p0.y, p1.y, p2.y, p3.y, t)

                val dt = 0.02f
                val nxX = catmullRom(p0.x, p1.x, p2.x, p3.x, (t + dt).coerceAtMost(1f))
                val nxY = catmullRom(p0.y, p1.y, p2.y, p3.y, (t + dt).coerceAtMost(1f))

                var dx = nxX - ptX
                var dy = nxY - ptY
                val len = hypot(dx, dy)
                var normX = prevNx
                var normY = prevNy
                if (len > 1e-5f) {
                    dx /= len
                    dy /= len
                    normX = -dy
                    normY = dx
                    prevNx = normX
                    prevNy = normY
                }

                val progress = (seg + t) / totalSegments.toFloat()
                val widthFactor = when (stroke.style) {
                    BrushStyle.TAPERED -> sin(progress * Math.PI).toFloat().coerceAtLeast(0.15f)
                    BrushStyle.CALLIGRAPHY -> {
                        val angle = atan2(dy, dx)
                        0.45f + 0.65f * kotlin.math.abs(cos(angle + 0.6f))
                    }
                    BrushStyle.ARROW -> if (progress > 0.94f) 0.55f else 1f
                    else -> 1f
                }

                val hw = baseHalfWidth * widthFactor * p1.pressure
                val baseIdx = outVerts * strideFloats
                vertexData[baseIdx] = ptX + normX * hw
                vertexData[baseIdx + 1] = ptY + normY * hw
                vertexData[baseIdx + 2] = 1f
                vertexData[baseIdx + 3] = progress

                vertexData[baseIdx + 4] = ptX - normX * hw
                vertexData[baseIdx + 5] = ptY - normY * hw
                vertexData[baseIdx + 6] = -1f
                vertexData[baseIdx + 7] = progress

                outVerts += 2
            }
        }
        return outVerts
    }

    private fun writeSingleQuad(cx: Float, cy: Float, hw: Float): Int {
        val coords = floatArrayOf(
            cx - hw, cy + hw, -1f, 0f,
            cx - hw, cy - hw, 1f, 0f,
            cx + hw, cy + hw, -1f, 1f,
            cx + hw, cy - hw, 1f, 1f
        )
        coords.copyInto(vertexData)
        return 4
    }

    private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
        val t2 = t * t
        val t3 = t2 * t
        return 0.5f * (
            (2f * p1) +
                (-p0 + p2) * t +
                (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                (-p0 + 3f * p1 - 3f * p2 + p3) * t3
            )
    }

    fun release() {
        if (program != 0) GLES32.glDeleteProgram(program)
        GLES32.glDeleteVertexArrays(1, vao, 0)
        GLES32.glDeleteBuffers(1, vbo, 0)
    }

    companion object {
        /**
         * Real-time exponential stabilizer for smooth hand-drawn input.
         */
        fun stabilizePoint(previous: SplinePoint?, rawX: Float, rawY: Float, stabilizer: Float): SplinePoint {
            if (previous == null || stabilizer <= 0.01f) return SplinePoint(rawX, rawY)
            val alpha = 1f - (stabilizer * 0.85f).coerceIn(0f, 0.85f)
            return SplinePoint(
                x = previous.x + (rawX - previous.x) * alpha,
                y = previous.y + (rawY - previous.y) * alpha
            )
        }
    }
}
