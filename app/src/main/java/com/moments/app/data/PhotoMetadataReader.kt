package com.moments.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PhotoMetadata(
    val dateLabel: String,
    val timeLabel: String,
    val aspectRatio: Float,
    val isVideo: Boolean = false,
    val durationMs: Long = 0L
)

object PhotoMetadataReader {
    private val exifFormats = listOf(
        SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US),
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    )
    private val videoDateFormats = listOf(
        SimpleDateFormat("yyyyMMdd'T'HHmmss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        },
        SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        },
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    )
    private val outDateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
    private val outTimeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun read(context: Context, uri: Uri): PhotoMetadata {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val isVideo = mime.startsWith("video/") ||
            uri.toString().contains("/video", ignoreCase = true)

        return if (isVideo) readVideo(context, uri) else readImage(context, uri)
    }

    private fun readVideo(context: Context, uri: Uri): PhotoMetadata {
        var parsedDate: Date? = null
        var ratio = 1.33f
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L

            if (w > 0 && h > 0) {
                val rotated = rot == 90 || rot == 270
                val rawRatio = if (rotated) h.toFloat() / w.toFloat() else w.toFloat() / h.toFloat()
                ratio = rawRatio.coerceIn(0.48f, 2.1f)
            }

            val rawDate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            if (!rawDate.isNullOrBlank()) {
                for (fmt in videoDateFormats) {
                    val d = runCatching { fmt.parse(rawDate) }.getOrNull()
                    if (d != null) {
                        parsedDate = d
                        break
                    }
                }
            }
        }
        runCatching { retriever.release() }

        if (parsedDate == null) {
            parsedDate = queryMediaStoreDate(context, uri)
        }
        val finalDate = parsedDate ?: Date()

        return PhotoMetadata(
            dateLabel = outDateFormat.format(finalDate),
            timeLabel = outTimeFormat.format(finalDate),
            aspectRatio = ratio,
            isVideo = true,
            durationMs = durationMs
        )
    }

    private fun readImage(context: Context, uri: Uri): PhotoMetadata {
        val resolver = context.contentResolver
        var parsedDate: Date? = null
        var orientation = ExifInterface.ORIENTATION_NORMAL

        runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!raw.isNullOrBlank()) {
                    for (fmt in exifFormats) {
                        val d = runCatching { fmt.parse(raw) }.getOrNull()
                        if (d != null) {
                            parsedDate = d
                            break
                        }
                    }
                }
            }
        }

        if (parsedDate == null) {
            parsedDate = queryMediaStoreDate(context, uri)
        }
        val finalDate = parsedDate ?: Date()

        var ratio = 1.33f
        runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, opts)
                val w = opts.outWidth
                val h = opts.outHeight
                if (w > 0 && h > 0) {
                    val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                        orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                        orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                        orientation == ExifInterface.ORIENTATION_TRANSVERSE
                    val rawRatio = if (rotated) h.toFloat() / w.toFloat() else w.toFloat() / h.toFloat()
                    ratio = rawRatio.coerceIn(0.48f, 2.1f)
                }
            }
        }

        return PhotoMetadata(
            dateLabel = outDateFormat.format(finalDate),
            timeLabel = outTimeFormat.format(finalDate),
            aspectRatio = ratio,
            isVideo = false,
            durationMs = 0L
        )
    }

    private fun queryMediaStoreDate(context: Context, uri: Uri): Date? {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    MediaStore.MediaColumns.DATE_TAKEN,
                    MediaStore.MediaColumns.DATE_MODIFIED
                ),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val takenIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
                    val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    val takenMs = if (takenIdx >= 0) cursor.getLong(takenIdx) else 0L
                    val modSec = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    return when {
                        takenMs > 0L -> Date(takenMs)
                        modSec > 0L -> Date(modSec * 1000L)
                        else -> null
                    }
                }
            }
        }
        return null
    }
}
