package com.boardinghousefinder.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.boardinghousefinder.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Free photo upload: the phone sends the picture straight to Cloudinary with an "unsigned" preset (no secret in the app). */
object PhotoUploader {
    private const val MAX_SIDE = 1600
    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).writeTimeout(60, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    val isConfigured: Boolean get() = BuildConfig.CLOUDINARY_CLOUD_NAME.isNotEmpty() && BuildConfig.CLOUDINARY_UPLOAD_PRESET.isNotEmpty()

    suspend fun upload(resolver: ContentResolver, uri: Uri): String = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            throw ApiException(0, "Photo upload is not set up. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET to local.properties and rebuild.")
        }
        val bytes = shrink(resolver, uri) ?: throw ApiException(0, "That picture could not be read.")
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", "photo.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
            .addFormDataPart("upload_preset", BuildConfig.CLOUDINARY_UPLOAD_PRESET)
            .addFormDataPart("folder", "boardinghouse-finder")
            .build()
        val request = Request.Builder().url("https://api.cloudinary.com/v1_1/${BuildConfig.CLOUDINARY_CLOUD_NAME}/image/upload").post(body).build()
        try {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                val json = try { JSONObject(text) } catch (e: Exception) { JSONObject() }
                val url = json.optString("secure_url")
                if (!response.isSuccessful || url.isEmpty()) {
                    val detail = json.optJSONObject("error")?.optString("message").orEmpty()
                    throw ApiException(response.code, "Photo upload failed" + if (detail.isNotEmpty()) " ($detail)." else ".")
                }
                url.replace("/upload/", "/upload/f_auto,q_auto,w_1280/")
            }
        } catch (e: IOException) {
            throw ApiException(0, "Could not reach the photo service. Check your internet connection.")
        }
    }

    /** Shrinks big phone photos (max 1600 px, JPEG) so uploads are quick. */
    private fun shrink(resolver: ContentResolver, uri: Uri): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val longest = maxOf(bitmap.width, bitmap.height)
        val scaled = if (longest > MAX_SIDE) {
            val f = MAX_SIDE.toFloat() / longest
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * f).toInt(), (bitmap.height * f).toInt(), true)
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return out.toByteArray()
    }
}
