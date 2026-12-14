package com.example.model

import androidx.compose.ui.graphics.Color

enum class ProjectMode {
    VIDEO,
    PHOTO
}

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class PreviewScale(val factor: Float, val label: String) {
    FULL(1.0f, "FULL"),
    HALF(0.5f, "HALF"),
    QUARTER(0.25f, "QUARTER")
}

enum class CodecMode(val label: String) {
    HARDWARE("Hardware"),
    SOFTWARE("Software")
}

enum class SortOption(val label: String) {
    NEWEST_FIRST("Newest date first"),
    OLDEST_FIRST("Oldest date first"),
    LARGEST_FIRST("Largest first"),
    SMALLEST_FIRST("Smallest first"),
    NAME_ASC("Name A → Z"),
    NAME_DESC("Name Z → A")
}

enum class AspectRatioOption(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    FREE("Free", null),
    R_9_16("9:16", 9f / 16f),
    R_1_1("1:1", 1f),
    R_16_9("16:9", 16f / 9f),
    R_4_5("4:5", 4f / 5f),
    R_5_8("5.8", 5f / 8f),
    R_3_4("3:4", 3f / 4f),
    R_4_3("4:3", 4f / 3f)
}

enum class LayerType {
    VIDEO,
    PHOTO,
    TEXT,
    DRAWING,
    AUDIO
}

enum class BlendModeType(val label: String, val glIndex: Int) {
    NORMAL("Normal", 0),
    LIGHTEN("LIGHTEN", 1),
    SCREEN("SCREEN", 2),
    DODGE("DODGE", 3),
    DARKEN("DARKEN", 4),
    MULTIPLY("MULTIPLY", 5),
    OVERLAY("OVERLAY", 6),
    HARD("HARD", 7),
    ISOLATE("ISOLATE", 8),
    CONTRAST("CONTRAST", 9),
    DIVIDE("DIVIDE", 10)
}

enum class MaskType(val label: String, val glIndex: Int) {
    NONE("None", 0),
    LINEAR("Linear", 1),
    MIRROR("Mirror", 2),
    RADIAL("Radial", 3),
    RECTANGLE("Rectangle", 4)
}

enum class MosaicStyle(val label: String, val glIndex: Int) {
    BLUR("BLUR", 0),
    GLASS("GLASS", 1),
    MOSAIC("MOSAIC", 2),
    HEXAGON("HEXAGON", 3),
    TRIANGLE("TRIANGLE", 4)
}

enum class MosaicShape(val label: String) {
    SQUARE("Square"),
    CIRCLE("Circle"),
    PILL("Pill"),
    TEARDROP("Teardrop")
}

enum class BrushStyle(val label: String) {
    SOLID("Solid"),
    TAPERED("Tapered"),
    DASHED("Dashed"),
    ARROW("Arrow"),
    NEON("Neon"),
    HIGHLIGHTER("Highlighter"),
    CALLIGRAPHY("Calligraphy"),
    ERASER("Eraser")
}

enum class GreenScreenPreviewMode(val label: String) {
    FINAL("Final Video"),
    ALPHA_MATTE("Alpha Matte (B&W)"),
    SPLIT_VIEW("Split View")
}

enum class ColorFillMode(val label: String) {
    AUTO("Auto"),
    SOLID("Solid"),
    GRADIENT("Gradient")
}

enum class TextAlignOption {
    LEFT,
    CENTER,
    RIGHT
}

enum class TextCaseOption {
    UPPER,
    TITLE,
    LOWER
}

enum class ThreeDAxisTab(val label: String) {
    YAW("Horizontal (Yaw)"),
    PITCH("Vertical (Pitch)"),
    ROLL("Roll (Z-Rotation)")
}

enum class CanvasBackgroundType {
    NONE,
    COLOR,
    GRADIENT,
    PATTERN,
    TEXTURE,
    IMAGE
}

enum class ExportFormat(val label: String) {
    MP4("MP4"),
    PNG("PNG")
}

enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    UHD_4K("4K 2160p", 3840, 2160),
    FHD_1080P("FHD 1080p", 1920, 1080),
    HD_720P("HD 720p", 1280, 720),
    SD_540P("SD 540p", 960, 540)
}

enum class ExportCodec(val label: String, val mimeType: String) {
    H264("H.264/AVC", "video/avc"),
    H265("H.265/HEVC", "video/hevc")
}

enum class ExportModeOption {
    VIDEO_FULL,
    AUDIO_ONLY,
    CURRENT_FRAME_PNG
}

data class CubicBezierCurve(
    val p1x: Float = 0.25f,
    val p1y: Float = 0.1f,
    val p2x: Float = 0.25f,
    val p2y: Float = 1.0f
) {
    fun evaluate(tInput: Float): Float {
        val t = tInput.coerceIn(0f, 1f)
        // Solve x(u) = t using Newton-Raphson then evaluate y(u)
        var u = t
        for (i in 0 until 6) {
            val x = cubicBezier(u, p1x, p2x) - t
            val dx = cubicBezierDerivative(u, p1x, p2x)
            if (kotlin.math.abs(dx) < 1e-5f) break
            u = (u - x / dx).coerceIn(0f, 1f)
        }
        return cubicBezier(u, p1y, p2y).coerceIn(-0.4f, 1.4f)
    }

    private fun cubicBezier(u: Float, p1: Float, p2: Float): Float {
        val inv = 1f - u
        return 3f * inv * inv * u * p1 + 3f * inv * u * u * p2 + u * u * u
    }

    private fun cubicBezierDerivative(u: Float, p1: Float, p2: Float): Float {
        val inv = 1f - u
        return 3f * inv * inv * p1 + 6f * inv * u * (p2 - p1) + 3f * u * u * (1f - p2)
    }
}

data class LayerKeyframe(
    val timeMs: Long,
    val offsetX: Float,
    val offsetY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val easing: CubicBezierCurve = CubicBezierCurve()
)

data class LayerTransform(
    val offsetX: Float = 0f,     // Normalized [-1..1] relative to canvas half-size
    val offsetY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false
)

data class GreenScreenParams(
    val enabled: Boolean = false,
    val keyColorArgb: Int = 0xFF1DB954.toInt(),
    val secondaryKeyColorArgb: Int? = null,
    val tolerance: Float = 0.35f,      // 0..1
    val edgeFeather: Float = 0.25f,    // 0..1
    val edgeChoke: Float = -0.15f,     // -1..1
    val deSpill: Float = 0.78f,        // 0..1
    val colorMatch: Float = 0.42f,     // 0..1
    val previewMode: GreenScreenPreviewMode = GreenScreenPreviewMode.FINAL,
    val reticleX: Float = 0.75f,
    val reticleY: Float = 0.28f
)

data class CropParams(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val fineAngleDeg: Float = 0f,
    val aspectRatio: AspectRatioOption = AspectRatioOption.ORIGINAL
)

data class HslChannelAdjust(
    val hue: Float = 0f,        // -180..180
    val saturation: Float = 0f, // -100..100
    val lightness: Float = 0f   // -100..100
)

data class AdjustParams(
    val opacity: Float = 1f,
    val exposure: Float = 0f,   // -100..100
    val saturation: Float = 0f, // -100..100
    val shadow: Float = 0f,     // -100..100
    val sharpen: Float = 0f,    // 0..100
    val hue: Float = 0f,        // -180..180
    val selectedHslChannel: Int = 0, // 0..7 (Red, Orange, Yellow, Green, Cyan, Blue, Purple, Magenta)
    val hslChannels: List<HslChannelAdjust> = List(8) { HslChannelAdjust() }
)

data class MaskParams(
    val type: MaskType = MaskType.NONE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val width: Float = 0.6f,
    val height: Float = 0.6f,
    val rotationDeg: Float = 0f,
    val feather: Float = 0.15f,
    val cornerRadius: Float = 0.08f,
    val inverted: Boolean = false
)

data class ThreeDParams(
    val yawDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val zoomScale: Float = 1f
)

data class ColorSpec(
    val mode: ColorFillMode = ColorFillMode.SOLID,
    val primaryColorArgb: Int = 0xFFFF3B30.toInt(),
    val secondaryColorArgb: Int = 0xFF2D8CFF.toInt(),
    val opacity: Float = 0.72f
)

data class EffectParams(
    val obliqueEnabled: Boolean = false,
    val obliqueDepth: Float = 3f,
    val obliqueAngleDeg: Float = 178f,
    val obliqueColor: ColorSpec = ColorSpec(),

    val outlineEnabled: Boolean = false,
    val outlineWeight: Float = 9f,
    val outlineColor: ColorSpec = ColorSpec(primaryColorArgb = 0xFFFFFFFF.toInt()),

    val glowEnabled: Boolean = false,
    val glowSpread: Float = 14f,
    val glowSize: Float = 16f,
    val glowColor: ColorSpec = ColorSpec(primaryColorArgb = 0xFF00E5A3.toInt()),

    val backgroundEnabled: Boolean = false,
    val backgroundType: Int = 1, // 1 or 2
    val backgroundCornerRadius: Float = 12f,
    val backgroundSize: Float = 16f,
    val backgroundColor: ColorSpec = ColorSpec(primaryColorArgb = 0xFF151923.toInt(), opacity = 0.85f)
)

data class MosaicParams(
    val enabled: Boolean = false,
    val style: MosaicStyle = MosaicStyle.MOSAIC,
    val shape: MosaicShape = MosaicShape.SQUARE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val width: Float = 0.42f,
    val height: Float = 0.35f,
    val rotationDeg: Float = 0f,
    val intensity: Float = 0.65f,
    val opacity: Float = 1f,
    val isBrushMode: Boolean = false,
    val brushStrokes: List<DrawingStroke> = emptyList()
)

data class BlendParams(
    val mode: BlendModeType = BlendModeType.NORMAL,
    val opacity: Float = 1f,
    val invertMask: Boolean = false,
    val solidBackgroundEnabled: Boolean = false,
    val solidBackgroundColorArgb: Int = 0xFF111520.toInt()
)

data class SpeedParams(
    val speedMultiplier: Float = 1f, // 0.25..5.0
    val keepPitch: Boolean = true,
    val useGraph: Boolean = false,
    val speedCurve: CubicBezierCurve = CubicBezierCurve(0.25f, 0.25f, 0.75f, 0.75f)
)

data class PerspectiveParams(
    // 4 corners in normalized layer UV space [0..1]
    val topLeftX: Float = 0f,
    val topLeftY: Float = 0f,
    val topRightX: Float = 1f,
    val topRightY: Float = 0f,
    val bottomLeftX: Float = 0f,
    val bottomLeftY: Float = 1f,
    val bottomRightX: Float = 1f,
    val bottomRightY: Float = 1f
) {
    val isModified: Boolean
        get() = topLeftX != 0f || topLeftY != 0f || topRightX != 1f || topRightY != 0f ||
            bottomLeftX != 0f || bottomLeftY != 1f || bottomRightX != 1f || bottomRightY != 1f
}

data class TextureOverlayParams(
    val enabled: Boolean = false,
    val imageUri: String? = null,
    val zoom: Float = 1f,
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val rotateDeg: Float = 0f,
    val opacity: Float = 1f
)

data class EraserStroke(
    val points: List<Pair<Float, Float>>, // Normalized layer coords 0..1
    val size: Float,
    val opacity: Float,
    val hardness: Float,
    val isRestore: Boolean
)

data class EraserMaskParams(
    val strokes: List<EraserStroke> = emptyList(),
    val inverted: Boolean = false
)

data class SplinePoint(
    val x: Float, // Canvas normalized [-1..1]
    val y: Float,
    val pressure: Float = 1f
)

data class DrawingStroke(
    val id: String,
    val points: List<SplinePoint>,
    val colorArgb: Int,
    val thickness: Float,
    val opacity: Float,
    val hardness: Float,
    val stabilizer: Float,
    val style: BrushStyle
)

data class TextLayerConfig(
    val text: String = "New Text",
    val fontId: String = "space_grotesk",
    val fontPath: String? = null,
    val emojiFontPath: String? = null,
    val fontSizeSp: Float = 36f,
    val lineSpacing: Float = 1.15f,
    val letterSpacing: Float = 0f,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val textCase: TextCaseOption = TextCaseOption.TITLE,
    val textColorArgb: Int = 0xFFFFFFFF.toInt()
)

data class CanvasBackgroundConfig(
    val type: CanvasBackgroundType = CanvasBackgroundType.COLOR,
    val primaryColorArgb: Int = 0xFF141824.toInt(),
    val secondaryColorArgb: Int = 0xFF283552.toInt(),
    val patternIndex: Int = 0,
    val textureIndex: Int = 0,
    val imageUri: String? = null,
    val blurLevel: Float = 0f // 0..1
)

data class StudioLayer(
    val id: String,
    val name: String,
    val type: LayerType,
    val mediaUri: String? = null,
    val startMs: Long = 0L,
    val durationMs: Long = 4500L,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val muted: Boolean = false,
    val volume: Float = 1f,
    val groupId: String? = null,
    val transform: LayerTransform = LayerTransform(),
    val keyframes: List<LayerKeyframe> = emptyList(),
    val greenScreen: GreenScreenParams = GreenScreenParams(),
    val crop: CropParams = CropParams(),
    val adjust: AdjustParams = AdjustParams(),
    val mask: MaskParams = MaskParams(),
    val threeD: ThreeDParams = ThreeDParams(),
    val effects: EffectParams = EffectParams(),
    val mosaic: MosaicParams = MosaicParams(),
    val blend: BlendParams = BlendParams(),
    val speed: SpeedParams = SpeedParams(),
    val perspective: PerspectiveParams = PerspectiveParams(),
    val textureOverlay: TextureOverlayParams = TextureOverlayParams(),
    val eraserMask: EraserMaskParams = EraserMaskParams(),
    val textConfig: TextLayerConfig? = null,
    val drawingStrokes: List<DrawingStroke> = emptyList()
)

data class StudioProject(
    val id: String,
    val name: String,
    val mode: ProjectMode,
    val createdAtMs: Long,
    val modifiedAtMs: Long,
    val aspectRatio: AspectRatioOption = AspectRatioOption.R_9_16,
    val canvasZoom: Float = 1f,
    val background: CanvasBackgroundConfig = CanvasBackgroundConfig(),
    val layers: List<StudioLayer> = emptyList(),
    val fileSizeBytes: Long = 0L
) {
    val totalDurationMs: Long
        get() = layers.maxOfOrNull { it.startMs + it.durationMs }?.coerceAtLeast(1000L) ?: 4500L
}

data class AppSettings(
    val allowUnlimitedVideoLayers: Boolean = false,
    val useSourceMediaFiles: Boolean = true,
    val lowQualityPreview: Boolean = false,
    val previewScale: PreviewScale = PreviewScale.FULL,
    val defaultPhotoDurationSec: Float = 4.5f,
    val defaultTransitionDurationSec: Float = 1.5f,
    val linkElementsToFrame: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val codecMode: CodecMode = CodecMode.HARDWARE
)

data class HardwareCapabilities(
    val maxEncoderSummary: String,
    val maxDecoderSummary: String,
    val supportsHevcEncoder: Boolean,
    val max4kConcurrentStreams: Int,
    val glVersionString: String = "OpenGL ES 3.2"
)

data class AudioTrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: String,
    val addedAtMs: Long,
    val sizeBytes: Long,
    val isFavorite: Boolean = false,
    val isExtractedFromVideo: Boolean = false
)

data class FontItem(
    val id: String,
    val displayName: String,
    val resId: Int? = null,
    val filePath: String? = null,
    val isEmojiFont: Boolean = false,
    val isCustomImported: Boolean = false,
    val isRecent: Boolean = false,
    val isFavorite: Boolean = false
)

data class ExportConfig(
    val format: ExportFormat = ExportFormat.MP4,
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val frameRate: Int = 60,
    val codec: ExportCodec = ExportCodec.H264,
    val bitrateMbps: Float = 8.0f,
    val modeOption: ExportModeOption = ExportModeOption.VIDEO_FULL
)

data class ExportProgressState(
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val outputUri: String? = null,
    val errorMessage: String? = null
)

val DefaultSwatchColors = listOf(
    0xFF000000.toInt(),
    0xFFFFFFFF.toInt(),
    0xFFFF3B30.toInt(),
    0xFFFF9500.toInt(),
    0xFFFFCC00.toInt(),
    0xFF34C759.toInt(),
    0xFF00C7BE.toInt(),
    0xFF007AFF.toInt(),
    0xFFAF52DE.toInt(),
    0xFFFF2D55.toInt()
)
