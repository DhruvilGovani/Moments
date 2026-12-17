package com.moments.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Compresses photos cleanly (max 1600px, WebP/JPEG) and uploads to Cloudinary's free tier
 * unsigned preset, returning the HTTPS secure_url.
 */
object CloudinaryUploader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun thumbnailUrl(url: String, width: Int = 640): String {
        return if (url.contains("res.cloudinary.com") && url.contains("/upload/") && !url.contains("/upload/w_")) {
            url.replace("/upload/", "/upload/w_$width,q_auto,f_auto/")
        } else {
            url
        }
    }

    fun upload(
        context: Context,
        uriString: String,
        cloudName: String,
        uploadPreset: String,
        folder: String
    ): String {
        if (uriString.startsWith("https://") || uriString.startsWith("http://")) {
            return uriString
        }
        val cleanCloud = cloudName.trim()
        val cleanPreset = uploadPreset.trim()
        if (cleanCloud.isEmpty() || cleanPreset.isEmpty()) {
            throw IllegalStateException("Set Cloudinary Cloud Name & Upload Preset in Settings first.")
        }

        val uri = Uri.parse(uriString)
        val compressedBytes = compressToMaxEdge(context, uri, maxEdge = 1600)

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", cleanPreset)
            .addFormDataPart("folder", folder)
            .addFormDataPart(
                "file",
                "moment_${System.currentTimeMillis()}.webp",
                compressedBytes.toRequestBody("image/webp".toMediaType())
            )
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cleanCloud/image/upload")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Cloudinary upload failed (${response.code}): $body")
            }
            val json = JSONObject(body)
            return json.getString("secure_url")
        }
    }

    private fun compressToMaxEdge(context: Context, uri: Uri, maxEdge: Int): ByteArray {
        val resolver = context.contentResolver
        var orientation = ExifInterface.ORIENTATION_NORMAL
        runCatching {
            resolver.openInputStream(uri)?.use { s ->
                orientation = ExifInterface(s).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { s -> BitmapFactory.decodeStream(s, null, bounds) }

        var sampleSize = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / sampleSize > maxEdge * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { s ->
            BitmapFactory.decodeStream(s, null, decodeOpts)
        } ?: throw IllegalStateException("Could not decode selected photo.")

        val rotated = applyExifRotation(decoded, orientation)
        val curLongest = max(rotated.width, rotated.height)
        val scaled = if (curLongest > maxEdge) {
            val scale = maxEdge.toFloat() / curLongest.toFloat()
            val w = (rotated.width * scale).toInt().coerceAtLeast(1)
            val h = (rotated.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, w, h, true).also {
                if (rotated !== decoded) rotated.recycle()
            }
        } else {
            rotated
        }

        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        scaled.compress(format, 85, out)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        return out.toByteArray()
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
