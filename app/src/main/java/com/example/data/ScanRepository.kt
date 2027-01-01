package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class ScanRepository(
    private val context: Context,
    private val scanDao: ScanDao,
) {
    val allScans: Flow<List<ScanEntity>> = scanDao.getAllScans()

    fun observeById(id: Long): Flow<ScanEntity?> = scanDao.observeScanById(id)

    suspend fun getById(id: Long): ScanEntity? = scanDao.getScanById(id)

    suspend fun insert(scan: ScanEntity): Long = scanDao.insertScan(scan)

    suspend fun update(scan: ScanEntity) = scanDao.updateScan(scan)

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        val existing = scanDao.getScanById(id)
        if (existing != null && existing.imagePath.isNotBlank()) {
            runCatching { File(existing.imagePath).delete() }
        }
        scanDao.deleteScanById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        val scansDir = File(context.filesDir, SCANS_DIR)
        if (scansDir.exists()) {
            scansDir.listFiles()?.forEach { runCatching { it.delete() } }
        }
        scanDao.clearAll()
    }

    suspend fun saveBitmapToInternal(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val scansDir = File(context.filesDir, SCANS_DIR).apply { mkdirs() }
        val file = File(scansDir, "scan_${System.currentTimeMillis()}.jpg")
        val scaled = scaleBitmapDown(bitmap, MAX_IMAGE_DIM)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        file.absolutePath
    }

    suspend fun loadBitmapFromUri(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null
            scaleBitmapDown(decoded, MAX_IMAGE_DIM)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from URI: $uri", e)
            null
        }
    }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val decoded = BitmapFactory.decodeFile(path) ?: return@withContext null
            scaleBitmapDown(decoded, MAX_IMAGE_DIM)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from path: $path", e)
            null
        }
    }

    fun rotateAndScaleBitmap(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        val scaled = scaleBitmapDown(bitmap, MAX_IMAGE_DIM)
        if (rotationDegrees == 0) return scaled
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true)
        if (rotated !== scaled) scaled.recycle()
        return rotated
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (max(width / inSampleSize, height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    companion object {
        private const val TAG = "ScanRepository"
        private const val SCANS_DIR = "scans"
        private const val MAX_IMAGE_DIM = 1280
    }
}
