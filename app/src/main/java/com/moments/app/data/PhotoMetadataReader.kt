package com.moments.app.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PhotoMetadata(
    val dateLabel: String,
    val timeLabel: String,
    val aspectRatio: Float
)

object PhotoMetadataReader {
    private val exifFormats = listOf(
        SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US),
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    )
    private val outDateFormat = SimpleDateFormat("dd/MM", Locale.getDefault())
    private val outTimeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun read(context: Context, uri: Uri): PhotoMetadata {
        val resolver = context.contentResolver
        var parsedDate: Date? = null
        var orientation = ExifInterface.ORIENTATION_NORMAL

        // 1. Try EXIF timestamp & orientation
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

        // 2. Fallback to MediaStore DATE_TAKEN / DATE_MODIFIED
        if (parsedDate == null) {
            runCatching {
                resolver.query(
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
                        when {
                            takenMs > 0L -> parsedDate = Date(takenMs)
                            modSec > 0L -> parsedDate = Date(modSec * 1000L)
                        }
                    }
                }
            }
        }

        val finalDate = parsedDate ?: Date()

        // 3. Read natural dimensions (respecting EXIF rotation)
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
            aspectRatio = ratio
        )
    }
}
