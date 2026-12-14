package com.example.ui.tools

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TextureOverlayParams
import com.example.ui.theme.SkyBlueAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * TextureTab.kt (Page 5)
 * Crisp light (#F6F8FC) sheet matching PDF Page 5:
 * Texture masked inside layer + thumbnail card + ON pill + Delete + Blue gallery button +
 * 5 blue-teal gradient sliders with vertical white pill '|' handles (synced with SelectionService gestures).
 */
@Composable
fun TextureTabPanel(
    params: TextureOverlayParams,
    onPickTexture: () -> Unit,
    onUpdate: (TextureOverlayParams) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = Color(0xFFF6F8FC),
        contentColor = Color(0xFF141923),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Texture", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF141923), modifier = Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.testTag("texture_done_button")) {
                    Icon(Icons.Default.Check, contentDescription = "Done", tint = SkyBlueAction)
                }
            }

            if (params.imageUri == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE6EAF2))
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                    ) {
                        Text(
                            "No texture selected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF4C5568)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SkyBlueAction)
                            .testTag("texture_pick_button")
                            .clickable(onClick = onPickTexture),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick Texture", tint = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalSpacingCard(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFD5DCE8)),
                        contentAlignment = Alignment.Center
                    ) {
                        UriBitmapThumbnail(
                            uriString = params.imageUri,
                            contentDescription = "Texture thumbnail",
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Texture", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color(0xFF141923))
                        Text("Masked inside layer", style = MaterialTheme.typography.labelSmall, color = Color(0xFF606A7E), maxLines = 1)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (params.enabled) SkyBlueAction else Color(0xFF9BA4B5))
                            .clickable { onUpdate(params.copy(enabled = !params.enabled)) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (params.enabled) "ON" else "OFF", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onUpdate(TextureOverlayParams()) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove Texture", tint = Color(0xFF2B3342))
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SkyBlueAction)
                            .testTag("texture_replace_button")
                            .clickable(onClick = onPickTexture),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Replace Texture", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                TextureGradientSlider("Zoom", String.format(Locale.US, "%.2fx", params.zoom), params.zoom, 0.25f..8f) {
                    onUpdate(params.copy(zoom = it))
                }
                TextureGradientSlider("Move X", "${(params.moveX * 100).roundToInt()}%", params.moveX, -2f..2f) {
                    onUpdate(params.copy(moveX = it))
                }
                TextureGradientSlider("Move Y", "${(params.moveY * 100).roundToInt()}%", params.moveY, -2f..2f) {
                    onUpdate(params.copy(moveY = it))
                }
                TextureGradientSlider("Rotate", "${params.rotateDeg.roundToInt()}°", params.rotateDeg, -180f..180f) {
                    onUpdate(params.copy(rotateDeg = it))
                }
                TextureGradientSlider("Opacity", "${(params.opacity * 100).roundToInt()}%", params.opacity, 0f..1f) {
                    onUpdate(params.copy(opacity = it))
                }
            }
        }
    }
}

private fun Modifier.horizontalSpacingCard(): Modifier = this
    .clip(RoundedCornerShape(14.dp))
    .background(Color(0xFFE9EDF5))
    .padding(10.dp)

@Composable
internal fun TextureGradientSlider(
    label: String,
    valueStr: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val fraction = ((value - range.start) / (range.endInclusive - range.start).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
    val curRange by rememberUpdatedState(range)
    val onUpdate by rememberUpdatedState(onChange)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xFF141923), fontWeight = FontWeight.Medium)
            Text(valueStr, style = MaterialTheme.typography.labelMedium, color = Color(0xFF141923), fontWeight = FontWeight.SemiBold)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(range) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onUpdate(curRange.start + f * (curRange.endInclusive - curRange.start))
                    }
                }
                .pointerInput(range) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onUpdate(curRange.start + f * (curRange.endInclusive - curRange.start))
                    }
                }
        ) {
            val trackH = 6.dp.toPx()
            val y = (size.height - trackH) * 0.5f
            val pad = 10.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val fillW = usableW * fraction

            drawRoundRect(
                color = Color(0xFFDDE3EE),
                topLeft = Offset(pad, y),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH * 0.5f)
            )
            if (fillW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF2979FF), Color(0xFF00D1B2))),
                    topLeft = Offset(pad, y),
                    size = Size(fillW, trackH),
                    cornerRadius = CornerRadius(trackH * 0.5f)
                )
            }

            val cx = pad + fillW
            val pillW = 12.dp.toPx()
            val pillH = 22.dp.toPx()
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - pillW * 0.5f, (size.height - pillH) * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillW * 0.5f)
            )
            drawRoundRect(
                color = Color(0xFFD0D7E5),
                topLeft = Offset(cx - pillW * 0.5f, (size.height - pillH) * 0.5f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillW * 0.5f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
            )
            drawLine(
                color = Color(0xFF1967D2),
                start = Offset(cx, (size.height - pillH * 0.45f) * 0.5f),
                end = Offset(cx, (size.height + pillH * 0.45f) * 0.5f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
internal fun UriBitmapThumbnail(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxDim / sampleSize > 256) sampleSize *= 2
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Texture, contentDescription = contentDescription, tint = Color(0xFF4C5568), modifier = Modifier.size(18.dp))
        }
    }
}
