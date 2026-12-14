package com.example.data

import android.content.Context
import com.example.model.AppSettings
import com.example.model.CodecMode
import com.example.model.PreviewScale
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SettingsRepository {
    private const val PREFS_NAME = "render_studio_settings"
    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _settings.value = AppSettings(
            allowUnlimitedVideoLayers = prefs.getBoolean("allow_unlimited_video", false),
            useSourceMediaFiles = prefs.getBoolean("use_source_media", true),
            lowQualityPreview = prefs.getBoolean("low_quality_preview", false),
            previewScale = PreviewScale.entries.getOrElse(prefs.getInt("preview_scale", 0)) { PreviewScale.FULL },
            defaultPhotoDurationSec = prefs.getFloat("default_photo_sec", 4.5f),
            defaultTransitionDurationSec = prefs.getFloat("default_trans_sec", 1.5f),
            linkElementsToFrame = prefs.getBoolean("link_elements", true),
            themeMode = ThemeMode.entries.getOrElse(prefs.getInt("theme_mode", 0)) { ThemeMode.DARK },
            codecMode = CodecMode.entries.getOrElse(prefs.getInt("codec_mode", 0)) { CodecMode.HARDWARE }
        )
    }

    fun update(context: Context, transform: (AppSettings) -> AppSettings) {
        init(context)
        val next = transform(_settings.value)
        _settings.value = next
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("allow_unlimited_video", next.allowUnlimitedVideoLayers)
            .putBoolean("use_source_media", next.useSourceMediaFiles)
            .putBoolean("low_quality_preview", next.lowQualityPreview)
            .putInt("preview_scale", next.previewScale.ordinal)
            .putFloat("default_photo_sec", next.defaultPhotoDurationSec)
            .putFloat("default_trans_sec", next.defaultTransitionDurationSec)
            .putBoolean("link_elements", next.linkElementsToFrame)
            .putInt("theme_mode", next.themeMode.ordinal)
            .putInt("codec_mode", next.codecMode.ordinal)
            .apply()
    }

    fun reset(context: Context) {
        update(context) { AppSettings() }
    }
}
