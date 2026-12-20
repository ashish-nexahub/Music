package com.aurawave.music.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.aurawave.music.audio.DemoTrackGenerator
import com.aurawave.music.model.ArtistGroup
import com.aurawave.music.model.MusicFolder
import com.aurawave.music.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(private val context: Context) {

    private val artCache = object : LruCache<Long, Bitmap>(64) {}

    suspend fun scanSongs(minDurationSec: Int): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val minDurationMs = minDurationSec * 1000L

        // 1. Scan MediaStore external audio (if permission granted; returns empty safely if denied)
        try {
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.SIZE)
                add(MediaStore.Audio.Media.DATE_ADDED)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.DATA)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add(MediaStore.Audio.Media.BITRATE)
                }
            }.toTypedArray()

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
            val selectionArgs = arrayOf(minDurationMs.toString())

            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val filePath = cursor.getString(dataCol) ?: ""
                    val file = File(filePath)
                    val folderPath = file.parent ?: "/Music"
                    val folderName = file.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Root"
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    val ext = file.extension.uppercase()
                    val (badge, lossless) = classifyFormat(ext, mime)
                    val rawBitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val bitrateKbps = if (rawBitrate > 0) rawBitrate / 1000 else estimateBitrate(cursor.getLong(sizeCol), cursor.getLong(durationCol))

                    val rawArtist = cursor.getString(artistCol)
                    val cleanArtist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val cleanAlbum = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") folderName else rawAlbum

                    songs.add(
                        Song(
                            id = id,
                            title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                                ?: file.nameWithoutExtension.ifBlank { "Untitled Track" },
                            artist = cleanArtist,
                            album = cleanAlbum,
                            albumId = cursor.getLong(albumIdCol),
                            durationMs = cursor.getLong(durationCol),
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedSec = cursor.getLong(dateCol),
                            uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                            filePath = filePath,
                            folderPath = folderPath,
                            folderName = folderName,
                            mimeType = mime,
                            bitrateKbps = bitrateKbps,
                            sampleRateHz = if (lossless) 48000 else 44100,
                            formatBadge = badge,
                            isLossless = lossless
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Storage permission not granted yet; demo tracks can still be scanned below.
        } catch (_: Throwable) {
            // Ignore unexpected MediaStore provider errors
        }

        // 2. Scan internal demo/sample folder
        val demoDir = DemoTrackGenerator.getDemoFolder(context)
        if (demoDir.exists()) {
            val files = demoDir.listFiles { f ->
                f.isFile && f.extension.lowercase() in setOf("wav", "flac", "mp3", "aac", "m4a", "ogg", "opus", "alac", "aiff")
            }?.sortedBy { it.name } ?: emptyList()

            files.forEachIndexed { index, file ->
                val durationMs = extractDurationMs(file)
                if (durationMs >= minDurationMs || minDurationSec == 0) {
                    val syntheticId = -10_000L - index
                    val ext = file.extension.uppercase()
                    val (badge, lossless) = classifyFormat(ext, "audio/$ext")
                    songs.add(
                        Song(
                            id = syntheticId,
                            title = file.nameWithoutExtension.replace(Regex("""^\d+\s*-\s*"""), ""),
                            artist = "Music Reference Audio",
                            album = "Studio Sound Check",
                            albumId = -1L,
                            durationMs = durationMs.coerceAtLeast(1000L),
                            sizeBytes = file.length(),
                            dateAddedSec = file.lastModified() / 1000L,
                            uri = Uri.fromFile(file),
                            filePath = file.absolutePath,
                            folderPath = demoDir.absolutePath,
                            folderName = demoDir.name,
                            mimeType = "audio/wav",
                            bitrateKbps = 1411,
                            sampleRateHz = 44100,
                            channelCount = 2,
                            formatBadge = badge,
                            isLossless = lossless
                        )
                    )
                }
            }
        }

        songs
    }

    fun groupByFolder(songs: List<Song>, hiddenFolders: Set<String>): List<MusicFolder> {
        return songs
            .filterNot { it.folderPath in hiddenFolders }
            .groupBy { it.folderPath }
            .map { (path, folderSongs) ->
                val first = folderSongs.first()
                MusicFolder(
                    path = path,
                    name = first.folderName,
                    relativePath = simplifyFolderPath(path),
                    songs = folderSongs,
                    totalDurationMs = folderSongs.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun groupByArtist(songs: List<Song>, hiddenFolders: Set<String>): List<ArtistGroup> {
        return songs
            .filterNot { it.folderPath in hiddenFolders }
            .groupBy { it.artist }
            .map { (artist, artistSongs) ->
                ArtistGroup(
                    name = artist,
                    songs = artistSongs,
                    albumCount = artistSongs.map { it.album }.distinct().size
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun albumArtUri(albumId: Long): Uri? {
        if (albumId <= 0L) return null
        return ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
        )
    }

    suspend fun loadAlbumArt(song: Song, preferEmbedded: Boolean = true): Bitmap? = withContext(Dispatchers.IO) {
        if (song.albumId > 0) {
            artCache.get(song.albumId)?.let { return@withContext it }
        }

        if (preferEmbedded) {
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, song.uri)
                val embedded = retriever.embeddedPicture
                retriever.release()
                if (embedded != null) {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    val bmp = BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                    if (bmp != null && song.albumId > 0) {
                        artCache.put(song.albumId, bmp)
                    }
                    return@withContext bmp
                }
            } catch (_: Throwable) {
            }
        }

        // Try MediaStore album thumbnail on API 29+
        if (song.albumId > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val bmp = context.contentResolver.loadThumbnail(song.uri, Size(400, 400), null)
                artCache.put(song.albumId, bmp)
                return@withContext bmp
            } catch (_: Throwable) {
            }
        }

        null
    }

    private fun extractDurationMs(file: File): Long {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 20000L
            retriever.release()
            dur
        } catch (_: Throwable) {
            20000L
        }
    }

    private fun simplifyFolderPath(path: String): String {
        return path
            .removePrefix("/storage/emulated/0/")
            .removePrefix("/storage/emulated/0")
            .ifBlank { "Internal Storage" }
    }

    companion object {
        fun classifyFormat(ext: String, mime: String): Pair<String, Boolean> {
            val e = ext.uppercase()
            val m = mime.lowercase()
            return when {
                e == "FLAC" || m.contains("flac") -> "FLAC" to true
                e == "WAV" || m.contains("wav") -> "WAV" to true
                e == "ALAC" || m.contains("alac") -> "ALAC" to true
                e == "AIFF" || e == "AIF" -> "AIFF" to true
                e == "OPUS" || m.contains("opus") -> "OPUS" to false
                e == "OGG" || m.contains("ogg") -> "OGG" to false
                e == "M4A" || e == "AAC" || m.contains("aac") || m.contains("mp4") -> "AAC" to false
                e == "MP3" || m.contains("mpeg") -> "MP3" to false
                else -> (e.ifBlank { "AUDIO" }) to false
            }
        }

        fun estimateBitrate(sizeBytes: Long, durationMs: Long): Int {
            if (sizeBytes <= 0 || durationMs <= 0) return 0
            return ((sizeBytes * 8.0) / durationMs).toInt()
        }
    }
}
