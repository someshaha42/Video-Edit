package com.example

import com.example.engine.SplineDrawingEngine
import com.example.model.BrushStyle
import com.example.model.ColorFillMode
import com.example.model.ColorSpec
import com.example.model.CubicBezierCurve
import com.example.model.DrawingStroke
import com.example.model.EditorToolId
import com.example.model.EffectParams
import com.example.model.EraserMaskParams
import com.example.model.EraserStroke
import com.example.model.GreenScreenParams
import com.example.model.HostActivityType
import com.example.model.MaskParams
import com.example.model.MaskType
import com.example.model.MosaicParams
import com.example.model.MosaicShape
import com.example.model.ProjectMode
import com.example.model.SpeedParams
import com.example.model.SplinePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioEngineUnitTest {

    @Test
    fun cubicBezierCurve_evaluatesEndpointsAndMidpoint() {
        val linear = CubicBezierCurve(0.25f, 0.25f, 0.75f, 0.75f)
        assertEquals(0f, linear.evaluate(0f), 0.01f)
        assertEquals(0.5f, linear.evaluate(0.5f), 0.05f)
        assertEquals(1f, linear.evaluate(1f), 0.01f)
    }

    @Test
    fun splineStabilizer_smoothsJitteryCoordinates() {
        val prev = SplinePoint(0f, 0f)
        val stabilized = SplineDrawingEngine.stabilizePoint(prev, 1f, 1f, stabilizer = 0.8f)
        assertTrue(stabilized.x in 0.25f..0.4f)
        assertTrue(stabilized.y in 0.25f..0.4f)
    }

    @Test
    fun toolRegistry_reusesSingleEditorActivityAndModules() {
        val videoTools = EditorToolId.dockToolsFor(ProjectMode.VIDEO)
        val photoTools = EditorToolId.dockToolsFor(ProjectMode.PHOTO)
        assertTrue(videoTools.all { it.hostActivity == HostActivityType.STUDIO_EDITOR_ACTIVITY })
        assertTrue(photoTools.all { it.hostActivity == HostActivityType.STUDIO_EDITOR_ACTIVITY })
        assertTrue(videoTools.contains(EditorToolId.AUDIO))
        assertTrue(!photoTools.contains(EditorToolId.AUDIO))
        assertTrue(!photoTools.contains(EditorToolId.SPEED))
    }

    @Test
    fun greenScreenParams_supportsSecondaryKeyColorAndReticle() {
        val initial = GreenScreenParams()
        assertNull(initial.secondaryKeyColorArgb)
        val updated = initial.copy(
            enabled = true,
            secondaryKeyColorArgb = 0xFF00AAFF.toInt(),
            reticleX = 0.4f,
            reticleY = 0.6f
        )
        assertEquals(0xFF00AAFF.toInt(), updated.secondaryKeyColorArgb)
        assertEquals(0.4f, updated.reticleX, 0.001f)
        assertEquals(0.6f, updated.reticleY, 0.001f)
    }

    @Test
    fun mosaicParams_supportsBrushStrokesAndTeardropShape() {
        val stroke = DrawingStroke(
            id = "m1",
            points = listOf(SplinePoint(0.1f, 0.2f), SplinePoint(0.3f, 0.4f)),
            colorArgb = 0xFFFFFFFF.toInt(),
            thickness = 24f,
            opacity = 1f,
            hardness = 0.8f,
            stabilizer = 0f,
            style = BrushStyle.SOLID
        )
        val mosaic = MosaicParams(
            enabled = true,
            shape = MosaicShape.TEARDROP,
            isBrushMode = true,
            brushStrokes = listOf(stroke)
        )
        assertEquals(MosaicShape.TEARDROP, mosaic.shape)
        assertTrue(mosaic.isBrushMode)
        assertEquals(1, mosaic.brushStrokes.size)
        assertEquals(2, mosaic.brushStrokes.first().points.size)
    }

    @Test
    fun effectParams_preservesGlowSizeBackgroundSizeAndColorSpec() {
        val gradientSpec = ColorSpec(
            mode = ColorFillMode.GRADIENT,
            primaryColorArgb = 0xFFFF0055.toInt(),
            secondaryColorArgb = 0xFF00BBFF.toInt(),
            opacity = 0.9f
        )
        val effects = EffectParams(
            glowEnabled = true,
            glowSize = 28f,
            glowColor = gradientSpec,
            backgroundEnabled = true,
            backgroundType = 2,
            backgroundSize = 32f
        )
        assertEquals(28f, effects.glowSize, 0.001f)
        assertEquals(32f, effects.backgroundSize, 0.001f)
        assertEquals(ColorFillMode.GRADIENT, effects.glowColor.mode)
        assertEquals(2, effects.backgroundType)
    }

    @Test
    fun eraserAndMaskAndSpeedParams_preserveUpdatedStates() {
        val eraser = EraserMaskParams(
            strokes = listOf(EraserStroke(listOf(0.5f to 0.5f), size = 40f, opacity = 1f, hardness = 0.7f, isRestore = false)),
            inverted = true
        )
        assertTrue(eraser.inverted)
        assertEquals(1, eraser.strokes.size)

        val mask = MaskParams(type = MaskType.RECTANGLE, feather = 0.22f, cornerRadius = 0.14f)
        assertEquals(MaskType.RECTANGLE, mask.type)
        assertEquals(4, MaskType.entries.count { it != MaskType.NONE })

        val speed = SpeedParams(speedMultiplier = 2.5f, keepPitch = false, useGraph = true)
        assertFalse(speed.keepPitch)
        assertTrue(speed.useGraph)
        assertEquals(2.5f, speed.speedMultiplier, 0.001f)
    }
}

