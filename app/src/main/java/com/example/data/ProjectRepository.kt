package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.model.AdjustParams
import com.example.model.AspectRatioOption
import com.example.model.BlendModeType
import com.example.model.BlendParams
import com.example.model.BrushStyle
import com.example.model.CanvasBackgroundConfig
import com.example.model.CanvasBackgroundType
import com.example.model.ColorFillMode
import com.example.model.ColorSpec
import com.example.model.CropParams
import com.example.model.CubicBezierCurve
import com.example.model.DrawingStroke
import com.example.model.EffectParams
import com.example.model.EraserMaskParams
import com.example.model.EraserStroke
import com.example.model.GreenScreenParams
import com.example.model.GreenScreenPreviewMode
import com.example.model.HslChannelAdjust
import com.example.model.LayerKeyframe
import com.example.model.LayerTransform
import com.example.model.LayerType
import com.example.model.MaskParams
import com.example.model.MaskType
import com.example.model.MosaicParams
import com.example.model.MosaicShape
import com.example.model.MosaicStyle
import com.example.model.PerspectiveParams
import com.example.model.ProjectMode
import com.example.model.SortOption
import com.example.model.SpeedParams
import com.example.model.SplinePoint
import com.example.model.StudioLayer
import com.example.model.StudioProject
import com.example.model.TextAlignOption
import com.example.model.TextCaseOption
import com.example.model.TextLayerConfig
import com.example.model.TextureOverlayParams
import com.example.model.ThreeDParams
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object ProjectRepository {

    private fun projectsDir(context: Context): File =
        File(context.filesDir, "projects").apply { mkdirs() }

    fun listProjects(context: Context, sortOption: SortOption = SortOption.NEWEST_FIRST): List<StudioProject> {
        val files = projectsDir(context).listFiles { f -> f.isFile && f.extension == "json" } ?: return emptyList()
        val loaded = files.mapNotNull { file ->
            try {
                fromJson(JSONObject(file.readText()), file.length())
            } catch (_: Exception) {
                null
            }
        }
        return when (sortOption) {
            SortOption.NEWEST_FIRST -> loaded.sortedByDescending { it.modifiedAtMs }
            SortOption.OLDEST_FIRST -> loaded.sortedBy { it.modifiedAtMs }
            SortOption.LARGEST_FIRST -> loaded.sortedByDescending { it.fileSizeBytes }
            SortOption.SMALLEST_FIRST -> loaded.sortedBy { it.fileSizeBytes }
            SortOption.NAME_ASC -> loaded.sortedBy { it.name.lowercase() }
            SortOption.NAME_DESC -> loaded.sortedByDescending { it.name.lowercase() }
        }
    }

    fun loadProject(context: Context, projectId: String): StudioProject? {
        val file = File(projectsDir(context), "$projectId.json")
        if (!file.exists()) return null
        return try {
            fromJson(JSONObject(file.readText()), file.length())
        } catch (_: Exception) {
            null
        }
    }

    fun saveProject(context: Context, project: StudioProject): StudioProject {
        val now = System.currentTimeMillis()
        val updated = project.copy(modifiedAtMs = now)
        val file = File(projectsDir(context), "${updated.id}.json")
        file.writeText(toJson(updated).toString())
        return updated.copy(fileSizeBytes = file.length())
    }

    fun deleteProjects(context: Context, projectIds: Set<String>) {
        projectIds.forEach { id ->
            File(projectsDir(context), "$id.json").delete()
        }
    }

    fun duplicateProject(context: Context, project: StudioProject): StudioProject {
        val now = System.currentTimeMillis()
        val copy = project.copy(
            id = UUID.randomUUID().toString(),
            name = "${project.name} Copy",
            createdAtMs = now,
            modifiedAtMs = now
        )
        return saveProject(context, copy)
    }

    fun createNewProject(
        context: Context,
        mode: ProjectMode,
        initialMediaUri: Uri? = null
    ): StudioProject {
        val existingCount = listProjects(context).size + 1
        val now = System.currentTimeMillis()
        val settings = SettingsRepository.settings.value
        val defaultPhotoMs = (settings.defaultPhotoDurationSec * 1000L).toLong()

        val initialLayers = if (initialMediaUri != null) {
            val durMs = if (mode == ProjectMode.VIDEO) {
                probeMediaDurationMs(context, initialMediaUri) ?: 5000L
            } else {
                defaultPhotoMs
            }
            listOf(
                StudioLayer(
                    id = UUID.randomUUID().toString(),
                    name = if (mode == ProjectMode.VIDEO) "Video 1" else "Photo 1",
                    type = if (mode == ProjectMode.VIDEO) LayerType.VIDEO else LayerType.PHOTO,
                    mediaUri = initialMediaUri.toString(),
                    startMs = 0L,
                    durationMs = durMs
                )
            )
        } else {
            emptyList()
        }

        val project = StudioProject(
            id = UUID.randomUUID().toString(),
            name = "New $existingCount",
            mode = mode,
            createdAtMs = now,
            modifiedAtMs = now,
            aspectRatio = if (mode == ProjectMode.VIDEO) AspectRatioOption.R_9_16 else AspectRatioOption.ORIGINAL,
            layers = initialLayers
        )
        return saveProject(context, project)
    }

    fun probeMediaDurationMs(context: Context, uri: Uri): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Exception) {
            null
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }
    }

    private fun toJson(p: StudioProject): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("mode", p.mode.name)
        put("createdAtMs", p.createdAtMs)
        put("modifiedAtMs", p.modifiedAtMs)
        put("aspectRatio", p.aspectRatio.name)
        put("canvasZoom", p.canvasZoom.toDouble())
        put("background", JSONObject().apply {
            put("type", p.background.type.name)
            put("primaryColorArgb", p.background.primaryColorArgb)
            put("secondaryColorArgb", p.background.secondaryColorArgb)
            put("patternIndex", p.background.patternIndex)
            put("textureIndex", p.background.textureIndex)
            put("imageUri", p.background.imageUri)
            put("blurLevel", p.background.blurLevel.toDouble())
        })
        put("layers", JSONArray().apply { p.layers.forEach { put(layerToJson(it)) } })
    }

    private fun fromJson(o: JSONObject, sizeBytes: Long): StudioProject {
        val bgObj = o.optJSONObject("background")
        val bg = if (bgObj != null) {
            CanvasBackgroundConfig(
                type = CanvasBackgroundType.valueOf(bgObj.optString("type", CanvasBackgroundType.COLOR.name)),
                primaryColorArgb = bgObj.optInt("primaryColorArgb", 0xFF141824.toInt()),
                secondaryColorArgb = bgObj.optInt("secondaryColorArgb", 0xFF283552.toInt()),
                patternIndex = bgObj.optInt("patternIndex", 0),
                textureIndex = bgObj.optInt("textureIndex", 0),
                imageUri = bgObj.optString("imageUri", "").takeIf { it.isNotEmpty() },
                blurLevel = bgObj.optDouble("blurLevel", 0.0).toFloat()
            )
        } else CanvasBackgroundConfig()

        val layersArr = o.optJSONArray("layers") ?: JSONArray()
        val layers = (0 until layersArr.length()).map { layerFromJson(layersArr.getJSONObject(it)) }

        return StudioProject(
            id = o.getString("id"),
            name = o.getString("name"),
            mode = ProjectMode.valueOf(o.optString("mode", ProjectMode.VIDEO.name)),
            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
            modifiedAtMs = o.optLong("modifiedAtMs", System.currentTimeMillis()),
            aspectRatio = AspectRatioOption.valueOf(o.optString("aspectRatio", AspectRatioOption.R_9_16.name)),
            canvasZoom = o.optDouble("canvasZoom", 1.0).toFloat(),
            background = bg,
            layers = layers,
            fileSizeBytes = sizeBytes
        )
    }

    private fun layerToJson(l: StudioLayer): JSONObject = JSONObject().apply {
        put("id", l.id)
        put("name", l.name)
        put("type", l.type.name)
        put("mediaUri", l.mediaUri)
        put("startMs", l.startMs)
        put("durationMs", l.durationMs)
        put("visible", l.visible)
        put("locked", l.locked)
        put("muted", l.muted)
        put("volume", l.volume.toDouble())
        put("groupId", l.groupId)
        put("transform", JSONObject().apply {
            put("ox", l.transform.offsetX.toDouble())
            put("oy", l.transform.offsetY.toDouble())
            put("sx", l.transform.scaleX.toDouble())
            put("sy", l.transform.scaleY.toDouble())
            put("rot", l.transform.rotationDeg.toDouble())
            put("fx", l.transform.flipHorizontal)
            put("fy", l.transform.flipVertical)
        })
        put("keyframes", JSONArray().apply {
            l.keyframes.forEach { k ->
                put(JSONObject().apply {
                    put("t", k.timeMs)
                    put("ox", k.offsetX.toDouble())
                    put("oy", k.offsetY.toDouble())
                    put("sx", k.scaleX.toDouble())
                    put("sy", k.scaleY.toDouble())
                    put("rot", k.rotationDeg.toDouble())
                    put("op", k.opacity.toDouble())
                    put("p1x", k.easing.p1x.toDouble())
                    put("p1y", k.easing.p1y.toDouble())
                    put("p2x", k.easing.p2x.toDouble())
                    put("p2y", k.easing.p2y.toDouble())
                })
            }
        })
        put("gs", JSONObject().apply {
            put("en", l.greenScreen.enabled)
            put("kc", l.greenScreen.keyColorArgb)
            l.greenScreen.secondaryKeyColorArgb?.let { put("skc", it) }
            put("tol", l.greenScreen.tolerance.toDouble())
            put("fth", l.greenScreen.edgeFeather.toDouble())
            put("chk", l.greenScreen.edgeChoke.toDouble())
            put("dsp", l.greenScreen.deSpill.toDouble())
            put("cm", l.greenScreen.colorMatch.toDouble())
            put("pm", l.greenScreen.previewMode.name)
            put("rx", l.greenScreen.reticleX.toDouble())
            put("ry", l.greenScreen.reticleY.toDouble())
        })
        put("crop", JSONObject().apply {
            put("l", l.crop.left.toDouble())
            put("t", l.crop.top.toDouble())
            put("r", l.crop.right.toDouble())
            put("b", l.crop.bottom.toDouble())
            put("ang", l.crop.fineAngleDeg.toDouble())
            put("ar", l.crop.aspectRatio.name)
        })
        put("adj", JSONObject().apply {
            put("op", l.adjust.opacity.toDouble())
            put("exp", l.adjust.exposure.toDouble())
            put("sat", l.adjust.saturation.toDouble())
            put("shd", l.adjust.shadow.toDouble())
            put("shp", l.adjust.sharpen.toDouble())
            put("hue", l.adjust.hue.toDouble())
            put("hsl", JSONArray().apply {
                l.adjust.hslChannels.forEach { ch ->
                    put(JSONObject().apply {
                        put("h", ch.hue.toDouble())
                        put("s", ch.saturation.toDouble())
                        put("l", ch.lightness.toDouble())
                    })
                }
            })
        })
        put("mask", JSONObject().apply {
            put("type", l.mask.type.name)
            put("cx", l.mask.centerX.toDouble())
            put("cy", l.mask.centerY.toDouble())
            put("w", l.mask.width.toDouble())
            put("h", l.mask.height.toDouble())
            put("rot", l.mask.rotationDeg.toDouble())
            put("fth", l.mask.feather.toDouble())
            put("cr", l.mask.cornerRadius.toDouble())
            put("inv", l.mask.inverted)
        })
        put("threeD", JSONObject().apply {
            put("yaw", l.threeD.yawDeg.toDouble())
            put("pitch", l.threeD.pitchDeg.toDouble())
            put("roll", l.threeD.rollDeg.toDouble())
            put("zoom", l.threeD.zoomScale.toDouble())
        })
        put("blend", JSONObject().apply {
            put("mode", l.blend.mode.name)
            put("op", l.blend.opacity.toDouble())
            put("inv", l.blend.invertMask)
            put("bgEn", l.blend.solidBackgroundEnabled)
            put("bgCol", l.blend.solidBackgroundColorArgb)
        })
        put("speed", JSONObject().apply {
            put("mul", l.speed.speedMultiplier.toDouble())
            put("kp", l.speed.keepPitch)
            put("ug", l.speed.useGraph)
            put("p1x", l.speed.speedCurve.p1x.toDouble())
            put("p1y", l.speed.speedCurve.p1y.toDouble())
            put("p2x", l.speed.speedCurve.p2x.toDouble())
            put("p2y", l.speed.speedCurve.p2y.toDouble())
        })
        put("persp", JSONObject().apply {
            put("tlx", l.perspective.topLeftX.toDouble())
            put("tly", l.perspective.topLeftY.toDouble())
            put("trx", l.perspective.topRightX.toDouble())
            put("try", l.perspective.topRightY.toDouble())
            put("blx", l.perspective.bottomLeftX.toDouble())
            put("bly", l.perspective.bottomLeftY.toDouble())
            put("brx", l.perspective.bottomRightX.toDouble())
            put("bry", l.perspective.bottomRightY.toDouble())
        })
        put("tex", JSONObject().apply {
            put("en", l.textureOverlay.enabled)
            put("uri", l.textureOverlay.imageUri)
            put("z", l.textureOverlay.zoom.toDouble())
            put("mx", l.textureOverlay.moveX.toDouble())
            put("my", l.textureOverlay.moveY.toDouble())
            put("rot", l.textureOverlay.rotateDeg.toDouble())
            put("op", l.textureOverlay.opacity.toDouble())
        })
        put("mosaic", JSONObject().apply {
            put("en", l.mosaic.enabled)
            put("st", l.mosaic.style.name)
            put("sh", l.mosaic.shape.name)
            put("cx", l.mosaic.centerX.toDouble())
            put("cy", l.mosaic.centerY.toDouble())
            put("w", l.mosaic.width.toDouble())
            put("h", l.mosaic.height.toDouble())
            put("rot", l.mosaic.rotationDeg.toDouble())
            put("int", l.mosaic.intensity.toDouble())
            put("op", l.mosaic.opacity.toDouble())
            put("bm", l.mosaic.isBrushMode)
            put("bst", strokesToJsonArray(l.mosaic.brushStrokes))
        })
        put("eraser", JSONObject().apply {
            put("inv", l.eraserMask.inverted)
            put("st", JSONArray().apply {
                l.eraserMask.strokes.forEach { st ->
                    put(JSONObject().apply {
                        put("sz", st.size.toDouble())
                        put("op", st.opacity.toDouble())
                        put("hd", st.hardness.toDouble())
                        put("res", st.isRestore)
                        put("pts", JSONArray().apply {
                            st.points.forEach { (px, py) ->
                                put(JSONObject().apply {
                                    put("x", px.toDouble())
                                    put("y", py.toDouble())
                                })
                            }
                        })
                    })
                }
            })
        })
        put("effects", JSONObject().apply {
            put("obEn", l.effects.obliqueEnabled)
            put("obD", l.effects.obliqueDepth.toDouble())
            put("obA", l.effects.obliqueAngleDeg.toDouble())
            put("obC", colorSpecToJson(l.effects.obliqueColor))
            put("olEn", l.effects.outlineEnabled)
            put("olW", l.effects.outlineWeight.toDouble())
            put("olC", colorSpecToJson(l.effects.outlineColor))
            put("glEn", l.effects.glowEnabled)
            put("glS", l.effects.glowSpread.toDouble())
            put("glSz", l.effects.glowSize.toDouble())
            put("glC", colorSpecToJson(l.effects.glowColor))
            put("bgEn", l.effects.backgroundEnabled)
            put("bgT", l.effects.backgroundType)
            put("bgR", l.effects.backgroundCornerRadius.toDouble())
            put("bgSz", l.effects.backgroundSize.toDouble())
            put("bgC", colorSpecToJson(l.effects.backgroundColor))
        })
        l.textConfig?.let { tc ->
            put("text", JSONObject().apply {
                put("txt", tc.text)
                put("fid", tc.fontId)
                put("fp", tc.fontPath)
                put("efp", tc.emojiFontPath)
                put("sz", tc.fontSizeSp.toDouble())
                put("ls", tc.lineSpacing.toDouble())
                put("lt", tc.letterSpacing.toDouble())
                put("it", tc.isItalic)
                put("ul", tc.isUnderline)
                put("al", tc.align.name)
                put("cs", tc.textCase.name)
                put("col", tc.textColorArgb)
            })
        }
        put("strokes", strokesToJsonArray(l.drawingStrokes))
    }

    private fun colorSpecToJson(c: ColorSpec): JSONObject = JSONObject().apply {
        put("m", c.mode.name)
        put("p", c.primaryColorArgb)
        put("s", c.secondaryColorArgb)
        put("op", c.opacity.toDouble())
    }

    private fun colorSpecFromOpt(o: JSONObject, key: String, fallback: ColorSpec): ColorSpec {
        val obj = o.optJSONObject(key)
        if (obj != null) {
            return ColorSpec(
                mode = runCatching { ColorFillMode.valueOf(obj.optString("m", ColorFillMode.SOLID.name)) }
                    .getOrDefault(ColorFillMode.SOLID),
                primaryColorArgb = obj.optInt("p", fallback.primaryColorArgb),
                secondaryColorArgb = obj.optInt("s", fallback.secondaryColorArgb),
                opacity = obj.optDouble("op", fallback.opacity.toDouble()).toFloat()
            )
        }
        return if (o.has(key)) fallback.copy(primaryColorArgb = o.optInt(key, fallback.primaryColorArgb)) else fallback
    }

    private fun strokesToJsonArray(strokes: List<DrawingStroke>): JSONArray = JSONArray().apply {
        strokes.forEach { st ->
            put(JSONObject().apply {
                put("id", st.id)
                put("col", st.colorArgb)
                put("th", st.thickness.toDouble())
                put("op", st.opacity.toDouble())
                put("hd", st.hardness.toDouble())
                put("sb", st.stabilizer.toDouble())
                put("sy", st.style.name)
                put("pts", JSONArray().apply {
                    st.points.forEach { pt ->
                        put(JSONObject().apply {
                            put("x", pt.x.toDouble())
                            put("y", pt.y.toDouble())
                            put("pr", pt.pressure.toDouble())
                        })
                    }
                })
            })
        }
    }

    private fun strokesFromJsonArray(arr: JSONArray?): List<DrawingStroke> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { i ->
            val s = arr.getJSONObject(i)
            val ptsArr = s.optJSONArray("pts") ?: JSONArray()
            val pts = (0 until ptsArr.length()).map { j ->
                val pt = ptsArr.getJSONObject(j)
                SplinePoint(
                    pt.getDouble("x").toFloat(),
                    pt.getDouble("y").toFloat(),
                    pt.optDouble("pr", 1.0).toFloat()
                )
            }
            DrawingStroke(
                id = s.getString("id"),
                points = pts,
                colorArgb = s.getInt("col"),
                thickness = s.getDouble("th").toFloat(),
                opacity = s.getDouble("op").toFloat(),
                hardness = s.getDouble("hd").toFloat(),
                stabilizer = s.getDouble("sb").toFloat(),
                style = BrushStyle.valueOf(s.optString("sy", BrushStyle.SOLID.name))
            )
        }
    }

    private fun layerFromJson(o: JSONObject): StudioLayer {
        val tr = o.optJSONObject("transform")
        val transform = if (tr != null) LayerTransform(
            offsetX = tr.optDouble("ox", 0.0).toFloat(),
            offsetY = tr.optDouble("oy", 0.0).toFloat(),
            scaleX = tr.optDouble("sx", 1.0).toFloat(),
            scaleY = tr.optDouble("sy", 1.0).toFloat(),
            rotationDeg = tr.optDouble("rot", 0.0).toFloat(),
            flipHorizontal = tr.optBoolean("fx", false),
            flipVertical = tr.optBoolean("fy", false)
        ) else LayerTransform()

        val kfsArr = o.optJSONArray("keyframes") ?: JSONArray()
        val keyframes = (0 until kfsArr.length()).map { i ->
            val k = kfsArr.getJSONObject(i)
            LayerKeyframe(
                timeMs = k.getLong("t"),
                offsetX = k.getDouble("ox").toFloat(),
                offsetY = k.getDouble("oy").toFloat(),
                scaleX = k.getDouble("sx").toFloat(),
                scaleY = k.getDouble("sy").toFloat(),
                rotationDeg = k.getDouble("rot").toFloat(),
                opacity = k.getDouble("op").toFloat(),
                easing = CubicBezierCurve(
                    k.optDouble("p1x", 0.25).toFloat(),
                    k.optDouble("p1y", 0.1).toFloat(),
                    k.optDouble("p2x", 0.25).toFloat(),
                    k.optDouble("p2y", 1.0).toFloat()
                )
            )
        }

        val gsObj = o.optJSONObject("gs")
        val gs = if (gsObj != null) GreenScreenParams(
            enabled = gsObj.optBoolean("en", false),
            keyColorArgb = gsObj.optInt("kc", 0xFF1DB954.toInt()),
            secondaryKeyColorArgb = if (gsObj.has("skc")) gsObj.optInt("skc") else null,
            tolerance = gsObj.optDouble("tol", 0.35).toFloat(),
            edgeFeather = gsObj.optDouble("fth", 0.25).toFloat(),
            edgeChoke = gsObj.optDouble("chk", -0.15).toFloat(),
            deSpill = gsObj.optDouble("dsp", 0.78).toFloat(),
            colorMatch = gsObj.optDouble("cm", 0.42).toFloat(),
            previewMode = GreenScreenPreviewMode.valueOf(gsObj.optString("pm", GreenScreenPreviewMode.FINAL.name)),
            reticleX = gsObj.optDouble("rx", 0.75).toFloat(),
            reticleY = gsObj.optDouble("ry", 0.28).toFloat()
        ) else GreenScreenParams()

        val cpObj = o.optJSONObject("crop")
        val crop = if (cpObj != null) CropParams(
            left = cpObj.optDouble("l", 0.0).toFloat(),
            top = cpObj.optDouble("t", 0.0).toFloat(),
            right = cpObj.optDouble("r", 1.0).toFloat(),
            bottom = cpObj.optDouble("b", 1.0).toFloat(),
            fineAngleDeg = cpObj.optDouble("ang", 0.0).toFloat(),
            aspectRatio = AspectRatioOption.valueOf(cpObj.optString("ar", AspectRatioOption.ORIGINAL.name))
        ) else CropParams()

        val adjObj = o.optJSONObject("adj")
        val adjust = if (adjObj != null) {
            val hslArr = adjObj.optJSONArray("hsl")
            val hslList = if (hslArr != null && hslArr.length() == 8) {
                (0 until 8).map { i ->
                    val c = hslArr.getJSONObject(i)
                    HslChannelAdjust(
                        c.optDouble("h", 0.0).toFloat(),
                        c.optDouble("s", 0.0).toFloat(),
                        c.optDouble("l", 0.0).toFloat()
                    )
                }
            } else List(8) { HslChannelAdjust() }
            AdjustParams(
                opacity = adjObj.optDouble("op", 1.0).toFloat(),
                exposure = adjObj.optDouble("exp", 0.0).toFloat(),
                saturation = adjObj.optDouble("sat", 0.0).toFloat(),
                shadow = adjObj.optDouble("shd", 0.0).toFloat(),
                sharpen = adjObj.optDouble("shp", 0.0).toFloat(),
                hue = adjObj.optDouble("hue", 0.0).toFloat(),
                hslChannels = hslList
            )
        } else AdjustParams()

        val mkObj = o.optJSONObject("mask")
        val mask = if (mkObj != null) MaskParams(
            type = MaskType.valueOf(mkObj.optString("type", MaskType.NONE.name)),
            centerX = mkObj.optDouble("cx", 0.5).toFloat(),
            centerY = mkObj.optDouble("cy", 0.5).toFloat(),
            width = mkObj.optDouble("w", 0.6).toFloat(),
            height = mkObj.optDouble("h", 0.6).toFloat(),
            rotationDeg = mkObj.optDouble("rot", 0.0).toFloat(),
            feather = mkObj.optDouble("fth", 0.15).toFloat(),
            cornerRadius = mkObj.optDouble("cr", 0.08).toFloat(),
            inverted = mkObj.optBoolean("inv", false)
        ) else MaskParams()

        val tdObj = o.optJSONObject("threeD")
        val threeD = if (tdObj != null) ThreeDParams(
            yawDeg = tdObj.optDouble("yaw", 0.0).toFloat(),
            pitchDeg = tdObj.optDouble("pitch", 0.0).toFloat(),
            rollDeg = tdObj.optDouble("roll", 0.0).toFloat(),
            zoomScale = tdObj.optDouble("zoom", 1.0).toFloat()
        ) else ThreeDParams()

        val blObj = o.optJSONObject("blend")
        val blend = if (blObj != null) BlendParams(
            mode = BlendModeType.valueOf(blObj.optString("mode", BlendModeType.NORMAL.name)),
            opacity = blObj.optDouble("op", 1.0).toFloat(),
            invertMask = blObj.optBoolean("inv", false),
            solidBackgroundEnabled = blObj.optBoolean("bgEn", false),
            solidBackgroundColorArgb = blObj.optInt("bgCol", 0xFF111520.toInt())
        ) else BlendParams()

        val spObj = o.optJSONObject("speed")
        val speed = if (spObj != null) SpeedParams(
            speedMultiplier = spObj.optDouble("mul", 1.0).toFloat(),
            keepPitch = spObj.optBoolean("kp", true),
            useGraph = spObj.optBoolean("ug", false),
            speedCurve = CubicBezierCurve(
                spObj.optDouble("p1x", 0.25).toFloat(),
                spObj.optDouble("p1y", 0.25).toFloat(),
                spObj.optDouble("p2x", 0.75).toFloat(),
                spObj.optDouble("p2y", 0.75).toFloat()
            )
        ) else SpeedParams()

        val psObj = o.optJSONObject("persp")
        val persp = if (psObj != null) PerspectiveParams(
            topLeftX = psObj.optDouble("tlx", 0.0).toFloat(),
            topLeftY = psObj.optDouble("tly", 0.0).toFloat(),
            topRightX = psObj.optDouble("trx", 1.0).toFloat(),
            topRightY = psObj.optDouble("try", 0.0).toFloat(),
            bottomLeftX = psObj.optDouble("blx", 0.0).toFloat(),
            bottomLeftY = psObj.optDouble("bly", 1.0).toFloat(),
            bottomRightX = psObj.optDouble("brx", 1.0).toFloat(),
            bottomRightY = psObj.optDouble("bry", 1.0).toFloat()
        ) else PerspectiveParams()

        val txObj = o.optJSONObject("tex")
        val texOverlay = if (txObj != null) TextureOverlayParams(
            enabled = txObj.optBoolean("en", false),
            imageUri = txObj.optString("uri", "").takeIf { it.isNotEmpty() },
            zoom = txObj.optDouble("z", 1.0).toFloat(),
            moveX = txObj.optDouble("mx", 0.0).toFloat(),
            moveY = txObj.optDouble("my", 0.0).toFloat(),
            rotateDeg = txObj.optDouble("rot", 0.0).toFloat(),
            opacity = txObj.optDouble("op", 1.0).toFloat()
        ) else TextureOverlayParams()

        val moObj = o.optJSONObject("mosaic")
        val mosaic = if (moObj != null) MosaicParams(
            enabled = moObj.optBoolean("en", false),
            style = MosaicStyle.valueOf(moObj.optString("st", MosaicStyle.MOSAIC.name)),
            shape = MosaicShape.valueOf(moObj.optString("sh", MosaicShape.SQUARE.name)),
            centerX = moObj.optDouble("cx", 0.5).toFloat(),
            centerY = moObj.optDouble("cy", 0.5).toFloat(),
            width = moObj.optDouble("w", 0.42).toFloat(),
            height = moObj.optDouble("h", 0.35).toFloat(),
            rotationDeg = moObj.optDouble("rot", 0.0).toFloat(),
            intensity = moObj.optDouble("int", 0.65).toFloat(),
            opacity = moObj.optDouble("op", 1.0).toFloat(),
            isBrushMode = moObj.optBoolean("bm", false),
            brushStrokes = strokesFromJsonArray(moObj.optJSONArray("bst"))
        ) else MosaicParams()

        val erObj = o.optJSONObject("eraser")
        val eraserMask = if (erObj != null) {
            val stArr = erObj.optJSONArray("st") ?: JSONArray()
            val erStrokes = (0 until stArr.length()).map { idx ->
                val e = stArr.getJSONObject(idx)
                val ptsArr = e.optJSONArray("pts") ?: JSONArray()
                val pts = (0 until ptsArr.length()).map { j ->
                    val pt = ptsArr.getJSONObject(j)
                    pt.getDouble("x").toFloat() to pt.getDouble("y").toFloat()
                }
                EraserStroke(
                    points = pts,
                    size = e.optDouble("sz", 68.0).toFloat(),
                    opacity = e.optDouble("op", 1.0).toFloat(),
                    hardness = e.optDouble("hd", 0.53).toFloat(),
                    isRestore = e.optBoolean("res", false)
                )
            }
            EraserMaskParams(strokes = erStrokes, inverted = erObj.optBoolean("inv", false))
        } else EraserMaskParams()

        val efObj = o.optJSONObject("effects")
        val defaultsEf = EffectParams()
        val effects = if (efObj != null) EffectParams(
            obliqueEnabled = efObj.optBoolean("obEn", false),
            obliqueDepth = efObj.optDouble("obD", 3.0).toFloat(),
            obliqueAngleDeg = efObj.optDouble("obA", 178.0).toFloat(),
            obliqueColor = colorSpecFromOpt(efObj, "obC", defaultsEf.obliqueColor),
            outlineEnabled = efObj.optBoolean("olEn", false),
            outlineWeight = efObj.optDouble("olW", 9.0).toFloat(),
            outlineColor = colorSpecFromOpt(efObj, "olC", defaultsEf.outlineColor),
            glowEnabled = efObj.optBoolean("glEn", false),
            glowSpread = efObj.optDouble("glS", 14.0).toFloat(),
            glowSize = efObj.optDouble("glSz", 16.0).toFloat(),
            glowColor = colorSpecFromOpt(efObj, "glC", defaultsEf.glowColor),
            backgroundEnabled = efObj.optBoolean("bgEn", false),
            backgroundType = efObj.optInt("bgT", 1),
            backgroundCornerRadius = efObj.optDouble("bgR", 12.0).toFloat(),
            backgroundSize = efObj.optDouble("bgSz", 16.0).toFloat(),
            backgroundColor = colorSpecFromOpt(efObj, "bgC", defaultsEf.backgroundColor)
        ) else defaultsEf

        val tcObj = o.optJSONObject("text")
        val textConfig = if (tcObj != null) TextLayerConfig(
            text = tcObj.optString("txt", "New Text"),
            fontId = tcObj.optString("fid", "space_grotesk"),
            fontPath = tcObj.optString("fp", "").takeIf { it.isNotEmpty() },
            emojiFontPath = tcObj.optString("efp", "").takeIf { it.isNotEmpty() },
            fontSizeSp = tcObj.optDouble("sz", 36.0).toFloat(),
            lineSpacing = tcObj.optDouble("ls", 1.15).toFloat(),
            letterSpacing = tcObj.optDouble("lt", 0.0).toFloat(),
            isItalic = tcObj.optBoolean("it", false),
            isUnderline = tcObj.optBoolean("ul", false),
            align = TextAlignOption.valueOf(tcObj.optString("al", TextAlignOption.CENTER.name)),
            textCase = TextCaseOption.valueOf(tcObj.optString("cs", TextCaseOption.TITLE.name)),
            textColorArgb = tcObj.optInt("col", 0xFFFFFFFF.toInt())
        ) else null

        val strokes = strokesFromJsonArray(o.optJSONArray("strokes"))

        return StudioLayer(
            id = o.getString("id"),
            name = o.getString("name"),
            type = LayerType.valueOf(o.getString("type")),
            mediaUri = o.optString("mediaUri", "").takeIf { it.isNotEmpty() },
            startMs = o.optLong("startMs", 0L),
            durationMs = o.optLong("durationMs", 4500L),
            visible = o.optBoolean("visible", true),
            locked = o.optBoolean("locked", false),
            muted = o.optBoolean("muted", false),
            volume = o.optDouble("volume", 1.0).toFloat(),
            groupId = o.optString("groupId", "").takeIf { it.isNotEmpty() },
            transform = transform,
            keyframes = keyframes,
            greenScreen = gs,
            crop = crop,
            adjust = adjust,
            mask = mask,
            threeD = threeD,
            effects = effects,
            mosaic = mosaic,
            blend = blend,
            speed = speed,
            perspective = persp,
            textureOverlay = texOverlay,
            eraserMask = eraserMask,
            textConfig = textConfig,
            drawingStrokes = strokes
        )
    }
}
