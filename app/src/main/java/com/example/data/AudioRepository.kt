package com.example.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.AudioTrackItem
import com.example.model.SortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.UUID

object AudioRepository {

    private fun catalogFile(context: Context): File =
        File(context.filesDir, "audio_library.json")

    fun loadTracks(context: Context, sortOption: SortOption = SortOption.NEWEST_FIRST): List<AudioTrackItem> {
        val f = catalogFile(context)
        val list = if (!f.exists()) {
            emptyList()
        } else {
            try {
                val arr = JSONArray(f.readText())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    AudioTrackItem(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        artist = o.optString("artist", "Local Audio"),
                        durationMs = o.optLong("durationMs", 15000L),
                        uri = o.getString("uri"),
                        addedAtMs = o.optLong("addedAtMs", System.currentTimeMillis()),
                        sizeBytes = o.optLong("sizeBytes", 0L),
                        isFavorite = o.optBoolean("isFavorite", false),
                        isExtractedFromVideo = o.optBoolean("isExtractedFromVideo", false)
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
        return sortTracks(list, sortOption)
    }

    fun sortTracks(tracks: List<AudioTrackItem>, sortOption: SortOption): List<AudioTrackItem> = when (sortOption) {
        SortOption.NEWEST_FIRST -> tracks.sortedByDescending { it.addedAtMs }
        SortOption.OLDEST_FIRST -> tracks.sortedBy { it.addedAtMs }
        SortOption.LARGEST_FIRST -> tracks.sortedByDescending { it.sizeBytes }
        SortOption.SMALLEST_FIRST -> tracks.sortedBy { it.sizeBytes }
        SortOption.NAME_ASC -> tracks.sortedBy { it.title.lowercase() }
        SortOption.NAME_DESC -> tracks.sortedByDescending { it.title.lowercase() }
    }

    suspend fun importAudioFromUri(context: Context, uri: Uri): AudioTrackItem? = withContext(Dispatchers.IO) {
        try {
            var name = "Audio Track"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nIdx >= 0) name = c.getString(nIdx) ?: name
                    if (sIdx >= 0) size = c.getLong(sIdx)
                }
            }
            val dir = File(context.filesDir, "audio_imports").apply { mkdirs() }
            val dest = File(dir, "${System.currentTimeMillis()}_${name.replace(Regex("[^a-zA-Z0-9._-]"), "_")}")
            context.contentResolver.openInputStream(uri)?.use { inp ->
                FileOutputStream(dest).use { out -> inp.copyTo(out) }
            }
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(dest.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Imported File"
            retriever.release()

            val item = AudioTrackItem(
                id = UUID.randomUUID().toString(),
                title = dest.nameWithoutExtension.substringAfter('_'),
                artist = artist,
                durationMs = durMs,
                uri = Uri.fromFile(dest).toString(),
                addedAtMs = System.currentTimeMillis(),
                sizeBytes = dest.length().coerceAtLeast(size)
            )
            saveAll(context, loadTracks(context) + item)
            item
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts native audio track from a selected video using MediaExtractor + MediaMuxer (no re-encode).
     */
    suspend fun extractAudioFromVideo(context: Context, videoUri: Uri): AudioTrackItem? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, videoUri, null)
            var audioIdx = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioIdx < 0 || audioFormat == null) return@withContext null

            val dir = File(context.filesDir, "audio_imports").apply { mkdirs() }
            val outFile = File(dir, "extracted_${System.currentTimeMillis()}.m4a")
            extractor.selectTrack(audioIdx)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(audioFormat)
            muxer.start()

            val buf = ByteBuffer.allocateDirect(256 * 1024)
            val info = android.media.MediaCodec.BufferInfo()
            while (true) {
                val sz = extractor.readSampleData(buf, 0)
                if (sz < 0) break
                info.offset = 0
                info.size = sz
                info.presentationTimeUs = extractor.sampleTime
                info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(muxTrack, buf, info)
                extractor.advance()
            }
            muxer.stop()
            muxer.release()
            muxer = null

            val durUs = if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                audioFormat.getLong(MediaFormat.KEY_DURATION)
            } else 10_000_000L

            val item = AudioTrackItem(
                id = UUID.randomUUID().toString(),
                title = "Extracted Audio ${System.currentTimeMillis() % 1000}",
                artist = "Extracted from Video",
                durationMs = durUs / 1000L,
                uri = Uri.fromFile(outFile).toString(),
                addedAtMs = System.currentTimeMillis(),
                sizeBytes = outFile.length(),
                isExtractedFromVideo = true
            )
            saveAll(context, loadTracks(context) + item)
            item
        } catch (_: Exception) {
            null
        } finally {
            try { extractor.release() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
        }
    }

    fun toggleFavorite(context: Context, trackId: String): List<AudioTrackItem> {
        val updated = loadTracks(context).map {
            if (it.id == trackId) it.copy(isFavorite = !it.isFavorite) else it
        }
        saveAll(context, updated)
        return updated
    }

    private fun saveAll(context: Context, items: List<AudioTrackItem>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("durationMs", t.durationMs)
                    put("uri", t.uri)
                    put("addedAtMs", t.addedAtMs)
                    put("sizeBytes", t.sizeBytes)
                    put("isFavorite", t.isFavorite)
                    put("isExtractedFromVideo", t.isExtractedFromVideo)
                }
            )
        }
        catalogFile(context).writeText(arr.toString())
    }
}
