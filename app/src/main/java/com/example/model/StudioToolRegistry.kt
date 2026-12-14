package com.example.model

/**
 * Enforces the Tool & Activity Management rule:
 * Every tool maps to an existing Activity and reusable Module.
 * New tools of the same category plug into the existing Activity + Module without creating extra Activities.
 */
enum class HostActivityType {
    MAIN_HOME_ACTIVITY,
    STUDIO_EDITOR_ACTIVITY
}

enum class EditorToolId(
    val label: String,
    val hostActivity: HostActivityType,
    val moduleName: String,
    val supportsVideo: Boolean = true,
    val supportsPhoto: Boolean = true
) {
    NONE("None", HostActivityType.STUDIO_EDITOR_ACTIVITY, "EditScreenUiService"),
    AUDIO("Audio", HostActivityType.STUDIO_EDITOR_ACTIVITY, "MusicImportService", supportsPhoto = false),
    TEXT("Text", HostActivityType.STUDIO_EDITOR_ACTIVITY, "AfterTextInputService"),
    FONTS("Fonts", HostActivityType.STUDIO_EDITOR_ACTIVITY, "FontService"),
    DRAWING("Drawing", HostActivityType.STUDIO_EDITOR_ACTIVITY, "DrawingService"),
    SPEED("Speed", HostActivityType.STUDIO_EDITOR_ACTIVITY, "SpeedService", supportsPhoto = false),
    KEYFRAME_GRAPH("Curve", HostActivityType.STUDIO_EDITOR_ACTIVITY, "KeyframeCubicGraph"),
    MASK("Mask", HostActivityType.STUDIO_EDITOR_ACTIVITY, "MaskingService"),
    ADJUST("Adjustment", HostActivityType.STUDIO_EDITOR_ACTIVITY, "AdjustOption"),
    BACKGROUND("Background", HostActivityType.STUDIO_EDITOR_ACTIVITY, "CanvasBackground"),
    GREEN_SCREEN("Chroma Key", HostActivityType.STUDIO_EDITOR_ACTIVITY, "GreenScreenRemove"),
    CROP("Crop", HostActivityType.STUDIO_EDITOR_ACTIVITY, "CropService"),
    TEXTURE("Texture", HostActivityType.STUDIO_EDITOR_ACTIVITY, "TextureTab"),
    ERASER("Eraser", HostActivityType.STUDIO_EDITOR_ACTIVITY, "EraserTool"),
    THREE_D("3D", HostActivityType.STUDIO_EDITOR_ACTIVITY, "ThreeDService"),
    EFFECT("Effects", HostActivityType.STUDIO_EDITOR_ACTIVITY, "EffectService"),
    MOSAIC("Mosaic", HostActivityType.STUDIO_EDITOR_ACTIVITY, "MosaicService"),
    BLEND("Blend", HostActivityType.STUDIO_EDITOR_ACTIVITY, "BlendMode"),
    PERSPECTIVE("Corner Pin", HostActivityType.STUDIO_EDITOR_ACTIVITY, "PerspectiveService"),
    CANVAS("Canvas", HostActivityType.STUDIO_EDITOR_ACTIVITY, "CanvasService"),
    EXPORT("Export", HostActivityType.STUDIO_EDITOR_ACTIVITY, "ExportService");

    companion object {
        fun dockToolsFor(mode: ProjectMode): List<EditorToolId> = listOf(
            AUDIO,
            TEXT,
            DRAWING,
            SPEED,
            MASK,
            ADJUST,
            BACKGROUND,
            GREEN_SCREEN,
            CROP,
            TEXTURE,
            ERASER,
            THREE_D,
            EFFECT,
            MOSAIC,
            BLEND,
            PERSPECTIVE,
            CANVAS
        ).filter {
            when (mode) {
                ProjectMode.VIDEO -> it.supportsVideo
                ProjectMode.PHOTO -> it.supportsPhoto
            }
        }
    }
}
