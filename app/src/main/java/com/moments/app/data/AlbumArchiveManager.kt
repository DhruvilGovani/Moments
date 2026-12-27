package com.moments.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ArchivePreview(
    val albumTitle: String,
    val location: String,
    val season: String,
    val momentCount: Int,
    val videoCount: Int,
    val sourceWasPrivate: Boolean
)

data class ImportedAlbumData(
    val album: AlbumEntity,
    val moments: List<MomentEntity>
)

/**
 * 100% offline .moments album archive exporter/importer.
 * - Uses standard ZIP format containing manifest.json + full-quality photos/videos under media/.
 * - Streams media via 64 KB buffers so large videos never overload memory.
 * - Encrypts imported media straight into PrivateVaultManager when imported as Private.
 */
object AlbumArchiveManager {
    private const val FORMAT_VERSION = 1
    private const val MANIFEST_NAME = "manifest.json"
    private const val MEDIA_DIR = "media/"
    private const val SHARE_CACHE_DIR = "shared_exports"
    private const val IMPORT_TEMP_DIR = "archive_import"
    private const val REGULAR_MEDIA_DIR = "regular_media"
    private const val BUFFER_BYTES = 64 * 1024
    private const val MAX_MANIFEST_BYTES = 5 * 1024 * 1024

    const val LARGE_EXPORT_THRESHOLD_BYTES: Long = 100L * 1024L * 1024L

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.1f GB", mb / 1024.0)
            mb >= 10.0 -> String.format(Locale.US, "%.0f MB", mb)
            mb >= 0.1 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", (bytes / 1024.0).coerceAtLeast(1.0))
        }
    }

    fun buildSafeFileName(title: String): String {
        val cleaned = title
            .trim()
            .replace(Regex("""[^A-Za-z0-9 _-]"""), "")
            .replace(Regex("""\s+"""), "_")
            .take(40)
            .ifBlank { "Moments_Album" }
        return "$cleaned.moments"
    }

    /** Estimates total uncompressed media bytes for size warnings before export. */
    suspend fun estimateExportBytes(
        context: Context,
        albumWithMoments: AlbumWithMoments
    ): Long = withContext(Dispatchers.IO) {
        val seenUris = mutableSetOf<String>()
        var total = 0L

        albumWithMoments.album.coverUri?.let { seenUris.add(it) }
        albumWithMoments.moments.forEach { seenUris.add(it.imageUri) }

        for (uriStr in seenUris) {
            total += getMediaSizeBytes(context, uriStr)
        }
        total
    }

    /** Writes an album archive directly into a user-selected document URI. */
    suspend fun exportToUri(
        context: Context,
        albumWithMoments: AlbumWithMoments,
        targetUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                writeArchiveStream(context, albumWithMoments, out)
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /** Writes a .moments archive into cacheDir/shared_exports/ for instant Android Share Sheet sharing. */
    suspend fun exportToShareFile(
        context: Context,
        albumWithMoments: AlbumWithMoments
    ): File? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, SHARE_CACHE_DIR)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        } else {
            dir.mkdirs()
        }

        val outFile = File(dir, buildSafeFileName(albumWithMoments.album.title))
        val ok = try {
            FileOutputStream(outFile).use { out ->
                writeArchiveStream(context, albumWithMoments, out)
            }
        } catch (_: Exception) {
            false
        }

        if (ok && outFile.exists() && outFile.length() > 0L) {
            outFile
        } else {
            outFile.delete()
            null
        }
    }

    /** Reads only manifest.json from a .moments archive to show a fast preview before importing. */
    suspend fun peekManifest(
        context: Context,
        archiveUri: Uri
    ): ArchivePreview? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(archiveUri)?.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zipIn ->
                    while (true) {
                        val entry = zipIn.nextEntry ?: break
                        if (entry.name == MANIFEST_NAME) {
                            val jsonBytes = readLimitedBytes(zipIn, MAX_MANIFEST_BYTES) ?: return@withContext null
                            val root = JSONObject(String(jsonBytes, Charsets.UTF_8))
                            val albumObj = root.optJSONObject("album") ?: return@withContext null
                            val momentsArr = root.optJSONArray("moments") ?: JSONArray()
                            var videos = 0
                            for (i in 0 until momentsArr.length()) {
                                if (momentsArr.optJSONObject(i)?.optBoolean("isVideo", false) == true) {
                                    videos++
                                }
                            }
                            return@withContext ArchivePreview(
                                albumTitle = albumObj.optString("title", "Shared Album").ifBlank { "Shared Album" },
                                location = albumObj.optString("location", "Personal Journal"),
                                season = albumObj.optString("season", "2026"),
                                momentCount = momentsArr.length(),
                                videoCount = videos,
                                sourceWasPrivate = root.optBoolean("sourceWasPrivate", false)
                            )
                        }
                        zipIn.closeEntry()
                    }
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Imports a .moments archive into local storage (normal or encrypted Private Vault)
     * and returns ready-to-insert Room entities with fresh IDs.
     */
    suspend fun importArchive(
        context: Context,
        archiveUri: Uri,
        importAsPrivate: Boolean
    ): ImportedAlbumData? = withContext(Dispatchers.IO) {
        if (importAsPrivate && !PrivateVaultManager.isUnlocked()) return@withContext null

        val tempDir = File(context.cacheDir, "$IMPORT_TEMP_DIR/${UUID.randomUUID()}").apply { mkdirs() }
        val regularDir = File(context.filesDir, REGULAR_MEDIA_DIR).apply { mkdirs() }
        val createdRegularFiles = mutableListOf<File>()
        val createdVaultUris = mutableListOf<String>()

        try {
            var manifestJson: JSONObject? = null
            val extractedFiles = mutableMapOf<String, File>()

            val opened = context.contentResolver.openInputStream(archiveUri)?.use { rawIn ->
                ZipInputStream(BufferedInputStream(rawIn)).use { zipIn ->
                    val buffer = ByteArray(BUFFER_BYTES)
                    while (true) {
                        val entry = zipIn.nextEntry ?: break
                        val name = entry.name
                        if (entry.isDirectory) {
                            zipIn.closeEntry()
                            continue
                        }
                        if (name == MANIFEST_NAME) {
                            val bytes = readLimitedBytes(zipIn, MAX_MANIFEST_BYTES)
                                ?: return@withContext null
                            manifestJson = JSONObject(String(bytes, Charsets.UTF_8))
                        } else if (isSafeMediaEntry(name)) {
                            val ext = safeExtensionFromName(name)
                            val outFile = File(tempDir, "${UUID.randomUUID()}.$ext")
                            FileOutputStream(outFile).use { out ->
                                while (true) {
                                    val read = zipIn.read(buffer)
                                    if (read <= 0) break
                                    out.write(buffer, 0, read)
                                }
                                out.flush()
                            }
                            extractedFiles[name] = outFile
                        }
                        zipIn.closeEntry()
                    }
                    true
                }
            } ?: false

            val root = manifestJson ?: return@withContext null
            if (!opened) return@withContext null
            val albumObj = root.optJSONObject("album") ?: return@withContext null
            val momentsArr = root.optJSONArray("moments") ?: JSONArray()

            // Map archive entry name -> stored URI (so coverUri can reuse the same moment file)
            val storedUriMap = mutableMapOf<String, String>()

            fun storeExtractedFile(entryName: String, isVideo: Boolean): String? {
                storedUriMap[entryName]?.let { return it }
                val tmpFile = extractedFiles[entryName] ?: return null
                if (!tmpFile.exists()) return null

                val stored = if (importAsPrivate) {
                    val enc = PrivateVaultManager.encryptIntoVault(context, Uri.fromFile(tmpFile), isVideo)
                    if (enc != null) createdVaultUris.add(enc)
                    enc
                } else {
                    val ext = safeExtensionFromName(entryName)
                    val dstFile = File(regularDir, "${UUID.randomUUID()}.$ext")
                    val copied = try {
                        FileInputStream(tmpFile).use { input ->
                            FileOutputStream(dstFile).use { output ->
                                copyStream(input, output)
                            }
                        }
                        true
                    } catch (_: Exception) {
                        dstFile.delete()
                        false
                    }
                    if (copied) {
                        createdRegularFiles.add(dstFile)
                        Uri.fromFile(dstFile).toString()
                    } else {
                        null
                    }
                }
                if (stored != null) storedUriMap[entryName] = stored
                return stored
            }

            val newAlbumId = "shared-${UUID.randomUUID()}"
            val importedMoments = mutableListOf<MomentEntity>()

            for (i in 0 until momentsArr.length()) {
                val mObj = momentsArr.optJSONObject(i) ?: continue
                val fileEntry = mObj.optString("file", "")
                if (fileEntry.isBlank()) continue
                val isVideo = mObj.optBoolean("isVideo", false)
                val storedUri = storeExtractedFile(fileEntry, isVideo) ?: continue

                importedMoments.add(
                    MomentEntity(
                        id = UUID.randomUUID().toString(),
                        albumId = newAlbumId,
                        title = mObj.optString("title", "Moment").take(25),
                        dateLabel = mObj.optString("dateLabel", "TODAY").take(16),
                        timeLabel = mObj.optString("timeLabel", "12:00").take(16),
                        aspectRatio = mObj.optDouble("aspectRatio", 1.33).toFloat().coerceIn(0.45f, 2.5f),
                        story = mObj.optString("story", "").take(500),
                        imageUri = storedUri,
                        sortOrder = mObj.optInt("sortOrder", importedMoments.size),
                        showTitle = mObj.optBoolean("showTitle", true),
                        isVideo = isVideo,
                        durationMs = mObj.optLong("durationMs", 0L).coerceAtLeast(0L)
                    )
                )
            }

            val coverEntry = if (albumObj.isNull("coverFile")) null else albumObj.optString("coverFile", "").ifBlank { null }
            val importedCoverUri = coverEntry?.let { storeExtractedFile(it, false) }

            val albumEntity = AlbumEntity(
                id = newAlbumId,
                title = albumObj.optString("title", "Shared Album").ifBlank { "Shared Album" }.take(25),
                location = albumObj.optString("location", "Personal Journal").ifBlank { "Personal Journal" }.take(25),
                season = albumObj.optString("season", "2026").ifBlank { "2026" }.take(16),
                subtitle = albumObj.optString("subtitle", "").take(90),
                coverUri = importedCoverUri,
                coverBiasX = albumObj.optDouble("coverBiasX", 0.0).toFloat().coerceIn(-1f, 1f),
                coverBiasY = albumObj.optDouble("coverBiasY", 0.0).toFloat().coerceIn(-1f, 1f),
                coverScale = albumObj.optDouble("coverScale", 1.0).toFloat().coerceIn(1f, 2.8f),
                showLocationPin = albumObj.optBoolean("showLocationPin", true),
                showLocation = albumObj.optBoolean("showLocation", true),
                showSeason = albumObj.optBoolean("showSeason", true),
                showSubtitle = albumObj.optBoolean("showSubtitle", true),
                sortOrder = 0,
                isPrivate = importAsPrivate,
                createdAt = System.currentTimeMillis()
            )

            ImportedAlbumData(album = albumEntity, moments = importedMoments)
        } catch (_: Exception) {
            createdRegularFiles.forEach { it.delete() }
            createdVaultUris.forEach { PrivateVaultManager.deleteStoredMedia(context, it) }
            null
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun writeArchiveStream(
        context: Context,
        albumWithMoments: AlbumWithMoments,
        outputStream: OutputStream
    ): Boolean {
        val album = albumWithMoments.album
        val orderedMoments = albumWithMoments.moments.sortedBy { it.sortOrder }

        return try {
            ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->
                val uriToEntry = mutableMapOf<String, String>()
                val momentsArray = JSONArray()

                fun writeMediaEntry(uriStr: String, isVideo: Boolean, preferredPrefix: String): String? {
                    uriToEntry[uriStr]?.let { return it }
                    val resolvedUri = resolveReadableUri(context, uriStr) ?: return null
                    val ext = resolveExportExtension(context, uriStr, resolvedUri, isVideo)
                    val entryName = "$MEDIA_DIR${preferredPrefix}_${UUID.randomUUID().toString().take(8)}.$ext"

                    val wrote = openMediaStream(context, resolvedUri)?.use { input ->
                        zipOut.putNextEntry(ZipEntry(entryName))
                        copyStream(input, zipOut)
                        zipOut.closeEntry()
                        true
                    } ?: false

                    return if (wrote) {
                        uriToEntry[uriStr] = entryName
                        entryName
                    } else {
                        null
                    }
                }

                orderedMoments.forEachIndexed { idx, moment ->
                    val prefix = String.format(Locale.US, "%03d", idx)
                    val entryName = writeMediaEntry(moment.imageUri, moment.isVideo, prefix) ?: return@forEachIndexed
                    momentsArray.put(
                        JSONObject().apply {
                            put("file", entryName)
                            put("title", moment.title)
                            put("dateLabel", moment.dateLabel)
                            put("timeLabel", moment.timeLabel)
                            put("aspectRatio", moment.aspectRatio.toDouble())
                            put("story", moment.story)
                            put("sortOrder", idx)
                            put("showTitle", moment.showTitle)
                            put("isVideo", moment.isVideo)
                            put("durationMs", moment.durationMs)
                        }
                    )
                }

                val coverEntry = album.coverUri?.let { cover ->
                    writeMediaEntry(cover, false, "cover")
                }

                val manifest = JSONObject().apply {
                    put("formatVersion", FORMAT_VERSION)
                    put("exportedAt", System.currentTimeMillis())
                    put("sourceWasPrivate", album.isPrivate)
                    put(
                        "album",
                        JSONObject().apply {
                            put("title", album.title)
                            put("location", album.location)
                            put("season", album.season)
                            put("subtitle", album.subtitle)
                            if (coverEntry != null) put("coverFile", coverEntry) else put("coverFile", JSONObject.NULL)
                            put("coverBiasX", album.coverBiasX.toDouble())
                            put("coverBiasY", album.coverBiasY.toDouble())
                            put("coverScale", album.coverScale.toDouble())
                            put("showLocationPin", album.showLocationPin)
                            put("showLocation", album.showLocation)
                            put("showSeason", album.showSeason)
                            put("showSubtitle", album.showSubtitle)
                        }
                    )
                    put("moments", momentsArray)
                }

                zipOut.putNextEntry(ZipEntry(MANIFEST_NAME))
                zipOut.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()
                zipOut.finish()
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun resolveReadableUri(context: Context, uriStr: String): String? {
        return if (PrivateVaultManager.isVaultUri(uriStr)) {
            PrivateVaultManager.decryptToCache(context, uriStr)
        } else {
            uriStr
        }
    }

    private fun openMediaStream(context: Context, resolvedUri: String): InputStream? {
        return try {
            if (resolvedUri.startsWith("file://")) {
                val path = Uri.parse(resolvedUri).path ?: return null
                FileInputStream(File(path))
            } else {
                context.contentResolver.openInputStream(Uri.parse(resolvedUri))
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun getMediaSizeBytes(context: Context, uriStr: String): Long {
        return try {
            when {
                PrivateVaultManager.isVaultUri(uriStr) -> {
                    val fileName = uriStr.removePrefix("vault://")
                    File(File(context.filesDir, "private_vault"), fileName).length().coerceAtLeast(0L)
                }
                uriStr.startsWith("file://") -> {
                    val path = Uri.parse(uriStr).path ?: return 0L
                    File(path).length().coerceAtLeast(0L)
                }
                else -> {
                    val uri = Uri.parse(uriStr)
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getLong(0).coerceAtLeast(0L) else 0L
                    } ?: 0L
                }
            }
        } catch (_: Exception) {
            0L
        }
    }

    private fun resolveExportExtension(
        context: Context,
        originalUri: String,
        resolvedUri: String,
        isVideo: Boolean
    ): String {
        val cleanName = originalUri.removeSuffix(".mvault")
        val fromPath = cleanName.substringAfterLast('.', "")
        if (fromPath.isNotBlank() && fromPath.length <= 5 && fromPath.all { it.isLetterOrDigit() }) {
            return fromPath.lowercase(Locale.US)
        }
        val mime = try {
            context.contentResolver.getType(Uri.parse(resolvedUri))
        } catch (_: Exception) {
            null
        }
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank() && fromMime.length <= 5) {
            return fromMime.lowercase(Locale.US)
        }
        return if (isVideo) "mp4" else "jpg"
    }

    private fun isSafeMediaEntry(name: String): Boolean {
        if (!name.startsWith(MEDIA_DIR)) return false
        if (name.contains("..") || name.contains('\\')) return false
        val fileName = name.removePrefix(MEDIA_DIR)
        return fileName.isNotBlank() && !fileName.contains('/')
    }

    private fun safeExtensionFromName(name: String): String {
        val ext = name.substringAfterLast('.', "")
        return if (ext.isNotBlank() && ext.length <= 5 && ext.all { it.isLetterOrDigit() }) {
            ext.lowercase(Locale.US)
        } else {
            "bin"
        }
    }

    private fun readLimitedBytes(input: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, read)
        }
        output.flush()
    }
}
