package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.FontItem
import java.io.File
import java.io.FileOutputStream

object FontRepository {

    private val typefaceCache = HashMap<String, Typeface>()
    private val recentIds = LinkedHashSet<String>()
    private val favoriteIds = HashSet<String>()

    private val builtInFonts = listOf(
        FontItem("permanent_marker", "PermanentMarker", resId = R.font.permanent_marker),
        FontItem("bebas_neue", "BebasNeue", resId = R.font.bebas_neue),
        FontItem("space_grotesk", "Space Grotesk", resId = R.font.space_grotesk),
        FontItem("plus_jakarta_sans", "Plus Jakarta Sans", resId = R.font.plus_jakarta_sans),
        FontItem("montserrat", "Montserrat", resId = R.font.montserrat),
        FontItem("playfair_display", "Playfair Display", resId = R.font.playfair_display),
        FontItem("jetbrains_mono", "JetBrains Mono", resId = R.font.jetbrains_mono)
    )

    fun listFonts(context: Context): List<FontItem> {
        val customDir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
        val customFonts = customDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".ttf", true) || it.name.endsWith(".otf", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val lower = file.name.lowercase()
                val isEmoji = lower.contains("emoji") || lower.contains("apple") || lower.contains("joy")
                FontItem(
                    id = "custom_${file.name}",
                    displayName = file.nameWithoutExtension,
                    filePath = file.absolutePath,
                    isEmojiFont = isEmoji,
                    isCustomImported = true,
                    isRecent = recentIds.contains("custom_${file.name}"),
                    isFavorite = favoriteIds.contains("custom_${file.name}")
                )
            } ?: emptyList()

        val defaults = builtInFonts.map {
            it.copy(
                isRecent = recentIds.contains(it.id),
                isFavorite = favoriteIds.contains(it.id)
            )
        }
        return customFonts + defaults
    }

    /**
     * Imports a user-selected .ttf / .otf font (including Apple/JoyPixels color emoji TTF)
     * into app-private storage so Typeface.createFromFile() works reliably offline.
     */
    fun importFontFromUri(context: Context, uri: Uri): FontItem? {
        return try {
            val fileName = resolveFileName(context, uri)
                ?: "custom_font_${System.currentTimeMillis()}.ttf"
            val sanitized = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val customDir = File(context.filesDir, "custom_fonts").apply { mkdirs() }
            val dest = File(customDir, sanitized)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            }
            // Validate via Typeface.createFromFile
            val tf = Typeface.createFromFile(dest)
            typefaceCache[dest.absolutePath] = tf
            val lower = sanitized.lowercase()
            val isEmoji = lower.contains("emoji") || lower.contains("apple") || lower.contains("joy")
            val id = "custom_${dest.name}"
            recentIds.add(id)
            FontItem(
                id = id,
                displayName = dest.nameWithoutExtension,
                filePath = dest.absolutePath,
                isEmojiFont = isEmoji,
                isCustomImported = true,
                isRecent = true
            )
        } catch (_: Exception) {
            null
        }
    }

    fun markUsed(fontId: String) {
        recentIds.add(fontId)
    }

    fun toggleFavorite(fontId: String) {
        if (!favoriteIds.add(fontId)) favoriteIds.remove(fontId)
    }

    fun loadTypeface(context: Context, fontId: String, filePath: String?): Typeface {
        if (filePath != null) {
            loadTypefaceFromPath(filePath)?.let { return it }
        }
        typefaceCache[fontId]?.let { return it }
        val builtIn = builtInFonts.firstOrNull { it.id == fontId }
        val tf = if (builtIn?.resId != null) {
            ResourcesCompat.getFont(context, builtIn.resId) ?: Typeface.DEFAULT
        } else {
            Typeface.DEFAULT
        }
        typefaceCache[fontId] = tf
        return tf
    }

    fun loadTypefaceFromPath(filePath: String): Typeface? {
        typefaceCache[filePath]?.let { return it }
        val file = File(filePath)
        if (!file.exists()) return null
        return try {
            Typeface.createFromFile(file).also { typefaceCache[filePath] = it }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }
}
