package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ObjectAnalysisResult(
    val name: String,
    val category: String,
    val estimatedPrice: String,
    val marketPriceRange: String,
    val currency: String,
    val priceNote: String,
    val rarityLevel: String,
    val rarityScore: Int,
    val rarityReason: String,
    val dangerLevel: String,
    val dangerScore: Int,
    val dangerReason: String,
    val safetyTip: String,
    val functionSummary: String,
    val keyFacts: List<String>,
    val confidencePercent: Int,
)

class ObjectAnalyzer {

    private val objectSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Nama spesifik objek dalam Bahasa Indonesia"),
            "category" to Schema.string(description = "Kategori singkat (Elektronik, Tanaman, Hewan, Makanan, Peralatan, Koleksi, Furnitur, Kendaraan, dll)"),
            "estimatedPrice" to Schema.string(description = "Estimasi harga wajar saat ini di lokasi pengguna dengan simbol mata uang (contoh: Rp 1.450.000 atau Gratis/Tidak diperjualbelikan)"),
            "marketPriceRange" to Schema.string(description = "Rentang harga pasaran lokal dari terendah hingga tertinggi (contoh: Rp 1.200.000 - Rp 1.800.000)"),
            "currency" to Schema.string(description = "Kode mata uang sesuai lokasi pengguna, contoh IDR, USD, SGD"),
            "priceNote" to Schema.string(description = "Alasan harga di lokasi tersebut (biaya impor, pajak, stok lokal, popularitas, atau kondisi umum)"),
            "rarityLevel" to Schema.enumeration(
                values = listOf("Umum", "Tidak Umum", "Langka", "Sangat Langka", "Eksklusif"),
                description = "Tingkat kelangkaan objek terutama di wilayah pengguna",
            ),
            "rarityScore" to Schema.integer(description = "Skor kelangkaan 1 sampai 100"),
            "rarityReason" to Schema.string(description = "Alasan mengapa objek memiliki tingkat kelangkaan tersebut"),
            "dangerLevel" to Schema.enumeration(
                values = listOf("Aman", "Perlu Hati-hati", "Berbahaya", "Sangat Berbahaya"),
                description = "Tingkat bahaya objek bagi manusia atau lingkungan",
            ),
            "dangerScore" to Schema.integer(description = "Skor bahaya 0 sampai 100 (0 sangat aman, 100 sangat berbahaya)"),
            "dangerReason" to Schema.string(description = "Alasan tingkat bahaya (misalnya racun, arus listrik, tajam, panas, kimia, atau tidak ada bahaya)"),
            "safetyTip" to Schema.string(description = "Satu saran keamanan praktis saat berinteraksi atau menyimpan objek ini"),
            "functionSummary" to Schema.string(description = "Penjelasan jelas mengenai fungsi dan kegunaan utama objek"),
            "keyFacts" to Schema.array(
                items = Schema.string(),
                description = "3 fakta menarik atau tips praktis singkat tentang objek ini",
            ),
            "confidencePercent" to Schema.integer(description = "Tingkat keyakinan identifikasi 0 sampai 100"),
        ),
    )

    private val systemPrompt = content {
        text(
            """
            Kamu adalah LensaHarga, pakar identifikasi objek, penilai barang, ahli biologi/keamanan, dan analis harga pasar lokal.
            Tugasmu: identifikasi objek utama di dalam gambar secara akurat, lalu berikan seluruh jawaban dalam Bahasa Indonesia yang jelas, ringkas, dan realistis.
            Selalu sesuaikan estimasi harga, rentang harga pasaran, mata uang, dan analisis kelangkaan berdasarkan lokasi tempat tinggal pengguna yang diberikan di prompt.
            Jika objek adalah makhluk hidup dilindungi, benda bersejarah, atau tidak diperjualbelikan secara umum, tetap jelaskan estimasi nilai pasar/koleksi/perawatan atau sebutkan dengan jelas bila tidak boleh diperjualbelikan beserta alasannya.
            Jika gambar buram atau tidak jelas, tetap identifikasi dugaan terbaik dengan confidencePercent yang rendah dan catatan jujur.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = objectSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    suspend fun analyzeObject(
        bitmap: Bitmap,
        location: LocationInfo,
    ): ObjectAnalysisResult {
        val prompt = content {
            image(bitmap)
            text(
                """
                Identifikasi objek utama pada foto ini.
                Lokasi tempat tinggal pengguna saat ini: ${location.promptDescription}.
                Sesuaikan estimasi harga, harga pasaran lokal, mata uang (${location.currencyCode}), ketersediaan/kelangkaan, dan tingkat bahaya untuk kondisi di lokasi tersebut.
                Berikan penjelasan fungsi, alasan harga, alasan kelangkaan, alasan tingkat bahaya, saran keamanan, dan 3 fakta menarik singkat.
                """.trimIndent()
            )
        }

        val rawJson = try {
            runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
        } catch (e: IllegalStateException) {
            if (e.message.orEmpty().contains("FirebaseApp is not initialized", ignoreCase = true)) {
                throw IllegalStateException(
                    "Konfigurasi Firebase (app/google-services.json) tidak ditemukan di APK ini. Pastikan file app/google-services.json ada di repo GitHub lalu build ulang APK.",
                    e,
                )
            }
            throw e
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model AI mengembalikan respons kosong. Silakan coba lagi.")
        }

        return parseResult(rawJson, location.currencyCode)
    }

    private fun parseResult(jsonString: String, defaultCurrency: String): ObjectAnalysisResult {
        val json = JSONObject(jsonString)
        val factsArray = json.optJSONArray("keyFacts")
        val facts = buildList {
            if (factsArray != null) {
                for (i in 0 until factsArray.length()) {
                    val item = factsArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return ObjectAnalysisResult(
            name = json.optString("name", "Objek Tidak Dikenal"),
            category = json.optString("category", "Umum"),
            estimatedPrice = json.optString("estimatedPrice", "-"),
            marketPriceRange = json.optString("marketPriceRange", "-"),
            currency = json.optString("currency", defaultCurrency).ifBlank { defaultCurrency },
            priceNote = json.optString("priceNote", ""),
            rarityLevel = json.optString("rarityLevel", "Umum"),
            rarityScore = json.optInt("rarityScore", 20).coerceIn(1, 100),
            rarityReason = json.optString("rarityReason", ""),
            dangerLevel = json.optString("dangerLevel", "Aman"),
            dangerScore = json.optInt("dangerScore", 5).coerceIn(0, 100),
            dangerReason = json.optString("dangerReason", ""),
            safetyTip = json.optString("safetyTip", ""),
            functionSummary = json.optString("functionSummary", ""),
            keyFacts = facts,
            confidencePercent = json.optInt("confidencePercent", 75).coerceIn(0, 100),
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    companion object {
        private const val TAG = "ObjectAnalyzer"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
