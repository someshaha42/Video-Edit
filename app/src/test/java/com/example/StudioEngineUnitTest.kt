package com.example

import com.example.engine.SplineDrawingEngine
import com.example.model.CubicBezierCurve
import com.example.model.EditorToolId
import com.example.model.HostActivityType
import com.example.model.ProjectMode
import com.example.model.SplinePoint
import org.junit.Assert.assertEquals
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
}
