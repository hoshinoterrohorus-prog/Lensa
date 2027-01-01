package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.BuildConfig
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
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Enhances scanned object photos using Cloudinary's signed upload API with
 * incoming AI transformation (`e_enhance/q_auto:best`).
 */
class CloudinaryEnhancer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun enhanceBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.IO) {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME.trim().trim('"')
        val apiKey = BuildConfig.CLOUDINARY_API_KEY.trim().trim('"')
        val apiSecret = BuildConfig.CLOUDINARY_API_SECRET.trim().trim('"')

        val missing = buildList {
            if (cloudName.isEmpty() || cloudName == PLACEHOLDER_CLOUD) add("CLOUDINARY_CLOUD_NAME")
            if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) add("CLOUDINARY_API_KEY")
            if (apiSecret.isEmpty() || apiSecret == PLACEHOLDER_SECRET) add("CLOUDINARY_API_SECRET")
        }
        if (missing.isNotEmpty()) {
            throw IllegalStateException(
                "Konfigurasi Cloudinary belum lengkap (${missing.joinToString(", ")}). Tambahkan di Secrets panel AI Studio / GitHub Secrets, atau pakai mode DEFAULT."
            )
        }

        val jpegBytes = compressForUpload(source)
        val enhancedUrl = uploadWithEnhance(cloudName, apiKey, apiSecret, jpegBytes)
        downloadBitmap(enhancedUrl)
    }

    private fun compressForUpload(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        return stream.toByteArray()
    }

    private fun uploadWithEnhance(
        cloudName: String,
        apiKey: String,
        apiSecret: String,
        jpegBytes: ByteArray,
    ): String {
        val timestamp = (System.currentTimeMillis() / 1000L).toString()
        // Parameters must be sorted alphabetically by key before appending api_secret for SHA-1 signing.
        val stringToSign = "timestamp=$timestamp&transformation=$ENHANCE_TRANSFORMATION$apiSecret"
        val signature = sha1Hex(stringToSign)

        val imageBody = jpegBytes.toRequestBody("image/jpeg".toMediaType())
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "scan.jpg", imageBody)
            .addFormDataPart("api_key", apiKey)
            .addFormDataPart("timestamp", timestamp)
            .addFormDataPart("transformation", ENHANCE_TRANSFORMATION)
            .addFormDataPart("signature", signature)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            .post(multipartBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.e(TAG, "Cloudinary upload failed (${response.code}): $bodyString")
                val detail = extractErrorMessage(bodyString)
                throw IOException(
                    when (response.code) {
                        401, 403 -> "Cloudinary ditolak (${response.code})${if (detail.isNotBlank()) ": $detail" else ". Periksa cloud name, API key, dan API secret."}"
                        404 -> "Cloud name Cloudinary '$cloudName' tidak ditemukan."
                        else -> "Cloudinary AI Enhance gagal (${response.code})${if (detail.isNotBlank()) ": $detail" else "."}"
                    }
                )
            }
            val json = JSONObject(bodyString)
            val secureUrl = json.optString("secure_url", "").ifBlank { json.optString("url", "") }
            if (secureUrl.isBlank()) {
                throw IOException("Cloudinary tidak mengembalikan URL foto hasil enhance.")
            }
            return secureUrl
        }
    }

    private fun downloadBitmap(imageUrl: String): Bitmap {
        val request = Request.Builder()
            .url(imageUrl)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Gagal mengunduh foto hasil Cloudinary (${response.code}).")
            }
            val bytes = response.body?.bytes()
                ?: throw IOException("Data foto hasil Cloudinary kosong.")
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IOException("Gagal membaca foto hasil Cloudinary.")
            return scaleDownIfHuge(decoded, MAX_ENHANCED_DIM)
        }
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun scaleDownIfHuge(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, w, h, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun extractErrorMessage(body: String): String {
        return try {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message").orEmpty()
                .ifBlank { json.optString("message") }
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val TAG = "CloudinaryEnhancer"
        private const val ENHANCE_TRANSFORMATION = "e_improve:50,e_sharpen:60,q_auto:best"
        private const val PLACEHOLDER_CLOUD = "YOUR_CLOUDINARY_CLOUD_NAME"
        private const val PLACEHOLDER_KEY = "YOUR_CLOUDINARY_API_KEY"
        private const val PLACEHOLDER_SECRET = "YOUR_CLOUDINARY_API_SECRET"
        private const val MAX_ENHANCED_DIM = 1600
    }
}
