package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import kotlin.math.max

/**
 * Enhances scanned object photos using PixelAPI (https://api.pixelapi.dev/v1/image/upscale)
 * via multipart upload and asynchronous job polling.
 */
class PixelApiEnhancer {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun isKeyConfigured(): Boolean {
        val key = BuildConfig.PIXELAPI_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun enhanceBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.PIXELAPI_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            throw IllegalStateException(
                "API key PixelAPI (PIXELAPI_KEY) belum diatur. Tambahkan PIXELAPI_KEY di Secrets panel AI Studio / GitHub Secrets, atau gunakan mode DEFAULT."
            )
        }

        val jpegBytes = compressForUpload(source)
        val generationId = submitUpscaleJob(apiKey, jpegBytes)
        val outputUrl = pollForResult(apiKey, generationId)
        downloadBitmap(outputUrl)
    }

    private fun compressForUpload(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
        return stream.toByteArray()
    }

    private fun submitUpscaleJob(apiKey: String, jpegBytes: ByteArray): String {
        val imageBody = jpegBytes.toRequestBody("image/jpeg".toMediaType())
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("image", "scan.jpg", imageBody)
            .addFormDataPart("scale", "2")
            .build()

        val request = Request.Builder()
            .url("$BASE_URL/image/upscale")
            .header("Authorization", "Bearer $apiKey")
            .header("User-Agent", USER_AGENT)
            .post(multipartBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                Log.e(TAG, "PixelAPI submit failed (${response.code}): $bodyString")
                val detail = extractErrorMessage(bodyString)
                throw IOException(
                    when (response.code) {
                        401, 403 -> "API key PixelAPI tidak valid atau ditolak (${response.code}). Periksa PIXELAPI_KEY Anda."
                        402 -> "Kredit PixelAPI habis. Silakan isi ulang atau gunakan mode DEFAULT."
                        else -> "PixelAPI gagal memulai AI Enhance (${response.code})${if (detail.isNotBlank()) ": $detail" else "."}"
                    }
                )
            }
            val json = JSONObject(bodyString)
            // Handle rare synchronous response if output_url is returned immediately
            val immediateId = json.optString("generation_id", "")
            if (immediateId.isBlank()) {
                throw IOException("PixelAPI tidak mengembalikan generation_id.")
            }
            return immediateId
        }
    }

    private suspend fun pollForResult(apiKey: String, generationId: String): String {
        val startMs = System.currentTimeMillis()
        while (System.currentTimeMillis() - startMs < POLL_TIMEOUT_MS) {
            delay(POLL_INTERVAL_MS)
            val request = Request.Builder()
                .url("$BASE_URL/image/$generationId")
                .header("Authorization", "Bearer $apiKey")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.e(TAG, "PixelAPI poll failed (${response.code}): $bodyString")
                    throw IOException("Gagal memeriksa status AI Enhance (${response.code}).")
                }
                val json = JSONObject(bodyString)
                val status = json.optString("status", "").lowercase()
                when (status) {
                    "completed", "succeeded", "done" -> {
                        val url = json.optString("output_url", "")
                        if (url.isBlank()) {
                            throw IOException("PixelAPI selesai namun URL hasil kosong.")
                        }
                        return url
                    }
                    "failed", "error", "cancelled" -> {
                        val reason = extractErrorMessage(bodyString)
                        throw IOException(
                            "Proses AI Enhance gagal di server PixelAPI${if (reason.isNotBlank()) ": $reason" else "."}"
                        )
                    }
                }
            }
        }
        throw IOException("Waktu proses AI Enhance PixelAPI habis. Coba lagi atau gunakan mode DEFAULT.")
    }

    private fun downloadBitmap(outputUrl: String): Bitmap {
        val request = Request.Builder()
            .url(outputUrl)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Gagal mengunduh foto hasil AI Enhance (${response.code}).")
            }
            val bytes = response.body?.bytes()
                ?: throw IOException("Data foto hasil AI Enhance kosong.")
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IOException("Gagal membaca foto hasil AI Enhance.")
            return scaleDownIfHuge(decoded, MAX_ENHANCED_DIM)
        }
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
            json.optString("error")
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("detail") }
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val TAG = "PixelApiEnhancer"
        private const val BASE_URL = "https://api.pixelapi.dev/v1"
        private const val USER_AGENT = "LensaHarga-Android/1.0"
        private const val PLACEHOLDER_KEY = "YOUR_PIXELAPI_KEY"
        private const val POLL_INTERVAL_MS = 2_500L
        private const val POLL_TIMEOUT_MS = 55_000L
        private const val MAX_ENHANCED_DIM = 1600
    }
}
