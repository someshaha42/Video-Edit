package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.LayerTransform
import com.example.model.StudioLayer
import com.example.ui.theme.EmeraldAccent
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * SelectionService.kt (Page 19)
 * Interactive bounding box overlay with:
 * - 1-finger drag position (with Red Dashed Center Snap Guides)
 * - 2-finger pinch zoom & twist rotate (center locked)
 * - 4 corner handles: Delete (TL), Duplicate (TR), Horizontal Flip (BL), Proportional Diagonal Resize (BR)
 * - Top vertical stretch & Right horizontal stretch cyan dot handles
 */
@Composable
fun SelectionServiceOverlay(
    layer: StudioLayer,
    onUpdateTransform: (LayerTransform) -> Unit,
    onDeleteLayer: () -> Unit,
    onDuplicateLayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTransform by rememberUpdatedState(layer.transform)
    val onUpdate by rememberUpdatedState(onUpdateTransform)
    val t = currentTransform
    val snapX = abs(t.offsetX) < 0.03f
    val snapY = abs(t.offsetY) < 0.03f

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val boxWidthPx = (widthPx * 0.56f * t.scaleX).coerceIn(110f, widthPx * 0.96f)
        val boxHeightPx = (heightPx * 0.44f * t.scaleY).coerceIn(110f, heightPx * 0.96f)
        val centerX = widthPx * 0.5f + t.offsetX * widthPx * 0.4f
        val centerY = heightPx * 0.5f + t.offsetY * heightPx * 0.4f

        // Red Dashed Center Snap Guides
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            if (snapX) {
                drawLine(
                    color = Color(0xFFFF3B30),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 2.5f,
                    pathEffect = dash
                )
            }
            if (snapY) {
                drawLine(
                    color = Color(0xFFFF3B30),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.5f,
                    pathEffect = dash
                )
            }
        }

        // Interactive Selection Box
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (centerX - boxWidthPx / 2f).roundToInt(),
                        (centerY - boxHeightPx / 2f).roundToInt()
                    )
                }
                .size(
                    with(density) { boxWidthPx.toDp() },
                    with(density) { boxHeightPx.toDp() }
                )
                .graphicsLayer { rotationZ = t.rotationDeg }
                .border(2.dp, EmeraldAccent)
                .pointerInput(layer.id) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val cur = currentTransform
                        val nextOx = (cur.offsetX + pan.x / (widthPx * 0.4f)).coerceIn(-1.2f, 1.2f)
                        val nextOy = (cur.offsetY + pan.y / (heightPx * 0.4f)).coerceIn(-1.2f, 1.2f)
                        val snappedOx = if (abs(nextOx) < 0.018f && zoom == 1f) 0f else nextOx
                        val snappedOy = if (abs(nextOy) < 0.018f && zoom == 1f) 0f else nextOy
                        onUpdate(
                            cur.copy(
                                offsetX = snappedOx,
                                offsetY = snappedOy,
                                scaleX = (cur.scaleX * zoom).coerceIn(0.2f, 5f),
                                scaleY = (cur.scaleY * zoom).coerceIn(0.2f, 5f),
                                rotationDeg = (cur.rotationDeg + rotation) % 360f
                            )
                        )
                    }
                }
        ) {
            // Top-Left: Delete
            HandleIconButton(
                icon = { Icon(Icons.Default.Close, contentDescription = "Delete Layer", tint = Color.White, modifier = Modifier.size(16.dp)) },
                bgColor = Color(0xFFE53935),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset((-15).dp, (-15).dp)
                    .testTag("selection_delete_handle"),
                onClick = onDeleteLayer
            )

            // Top-Right: Duplicate
            HandleIconButton(
                icon = { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate Layer", tint = Color.Black, modifier = Modifier.size(15.dp)) },
                bgColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(15.dp, (-15).dp)
                    .testTag("selection_duplicate_handle"),
                onClick = onDuplicateLayer
            )

            // Bottom-Left: Horizontal Flip
            HandleIconButton(
                icon = { Icon(Icons.Default.Flip, contentDescription = "Flip Horizontal", tint = Color.Black, modifier = Modifier.size(15.dp)) },
                bgColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset((-15).dp, 15.dp)
                    .testTag("selection_flip_handle"),
                onClick = { onUpdate(currentTransform.copy(flipHorizontal = !currentTransform.flipHorizontal)) }
            )

            // Bottom-Right: Proportional Diagonal Drag-to-Resize
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(15.dp, 15.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent)
                    .border(1.5.dp, Color.White, CircleShape)
                    .testTag("selection_resize_handle")
                    .pointerInput(layer.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val cur = currentTransform
                            val delta = ((drag.x + drag.y) / (widthPx * 0.45f))
                            val ratio = if (cur.scaleX > 0.01f) cur.scaleY / cur.scaleX else 1f
                            val nextSx = (cur.scaleX + delta).coerceIn(0.25f, 5f)
                            val nextSy = (nextSx * ratio).coerceIn(0.25f, 5f)
                            onUpdate(cur.copy(scaleX = nextSx, scaleY = nextSy))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.OpenInFull, contentDescription = "Resize", tint = Color.Black, modifier = Modifier.size(15.dp))
            }

            // Top Stretch Dot (32dp touch target wrapping cyan/white dot)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-16).dp)
                    .size(32.dp)
                    .testTag("selection_top_stretch_dot")
                    .pointerInput(layer.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val cur = currentTransform
                            val nextSy = (cur.scaleY - (drag.y / (heightPx * 0.28f))).coerceIn(0.2f, 5f)
                            onUpdate(cur.copy(scaleY = nextSy))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10C4F8))
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            // Right Stretch Dot (32dp touch target wrapping cyan/white dot)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 16.dp)
                    .size(32.dp)
                    .testTag("selection_right_stretch_dot")
                    .pointerInput(layer.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val cur = currentTransform
                            val nextSx = (cur.scaleX + (drag.x / (widthPx * 0.32f))).coerceIn(0.2f, 5f)
                            onUpdate(cur.copy(scaleX = nextSx))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10C4F8))
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HandleIconButton(
    icon: @Composable () -> Unit,
    bgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}
