package com.example.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * - 4 corner handles: Delete (TL), Duplicate (TR), Horizontal Flip (BL), Proportional Resize (BR)
 * - Top & Right stretch dot handles
 */
@Composable
fun SelectionServiceOverlay(
    layer: StudioLayer,
    onUpdateTransform: (LayerTransform) -> Unit,
    onDeleteLayer: () -> Unit,
    onDuplicateLayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = layer.transform
    val snapX = abs(t.offsetX) < 0.03f
    val snapY = abs(t.offsetY) < 0.03f

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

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
                .pointerInput(layer.id, t) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        val nextOx = (t.offsetX + pan.x / (widthPx * 0.4f)).coerceIn(-1.2f, 1.2f)
                        val nextOy = (t.offsetY + pan.y / (heightPx * 0.4f)).coerceIn(-1.2f, 1.2f)
                        val snappedOx = if (abs(nextOx) < 0.025f && zoom == 1f) 0f else nextOx
                        val snappedOy = if (abs(nextOy) < 0.025f && zoom == 1f) 0f else nextOy
                        onUpdateTransform(
                            t.copy(
                                offsetX = snappedOx,
                                offsetY = snappedOy,
                                scaleX = (t.scaleX * zoom).coerceIn(0.2f, 5f),
                                scaleY = (t.scaleY * zoom).coerceIn(0.2f, 5f),
                                rotationDeg = (t.rotationDeg + rotation) % 360f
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
                    .offset((-14).dp, (-14).dp)
                    .testTag("selection_delete_handle"),
                onClick = onDeleteLayer
            )

            // Top-Right: Duplicate
            HandleIconButton(
                icon = { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate Layer", tint = Color.Black, modifier = Modifier.size(15.dp)) },
                bgColor = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(14.dp, (-14).dp)
                    .testTag("selection_duplicate_handle"),
                onClick = onDuplicateLayer
            )

            // Bottom-Left: Horizontal Flip
            HandleIconButton(
                icon = { Icon(Icons.Default.Flip, contentDescription = "Flip Horizontal", tint = Color.Black, modifier = Modifier.size(15.dp)) },
                bgColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset((-14).dp, 14.dp)
                    .testTag("selection_flip_handle"),
                onClick = { onUpdateTransform(t.copy(flipHorizontal = !t.flipHorizontal)) }
            )

            // Bottom-Right: Proportional Resize step/drag
            HandleIconButton(
                icon = { Icon(Icons.Default.OpenInFull, contentDescription = "Resize", tint = Color.Black, modifier = Modifier.size(15.dp)) },
                bgColor = EmeraldAccent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(14.dp, 14.dp)
                    .testTag("selection_resize_handle"),
                onClick = {
                    val next = if (t.scaleX > 1.3f) 1f else 1.25f
                    onUpdateTransform(t.copy(scaleX = next, scaleY = next))
                }
            )

            // Top Stretch Dot
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent)
                    .border(1.5.dp, Color.White, CircleShape)
            )

            // Right Stretch Dot
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 6.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent)
                    .border(1.5.dp, Color.White, CircleShape)
            )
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
            .size(28.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}
