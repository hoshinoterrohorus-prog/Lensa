package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.DefaultLocation
import com.example.data.LocationHelper
import com.example.data.LocationInfo
import com.example.data.ObjectAnalyzer
import com.example.data.ScanEntity
import com.example.data.ScanRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(val previewBitmap: Bitmap?) : ScanUiState
    data class Error(val message: String, val lastBitmap: Bitmap? = null) : ScanUiState
}

enum class HistoryFilter {
    ALL,
    RARE,
    DANGER,
}

class ScannerViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = ScanRepository(application, database.scanDao())
    private val locationHelper = LocationHelper(application)
    private val analyzer = ObjectAnalyzer()

    val allScans: StateFlow<List<ScanEntity>> = repository.allScans.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _currentLocation = MutableStateFlow(DefaultLocation)
    val currentLocation: StateFlow<LocationInfo> = _currentLocation.asStateFlow()

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    private val _locationMessage = MutableStateFlow<String?>(null)
    val locationMessage: StateFlow<String?> = _locationMessage.asStateFlow()

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _isRepricing = MutableStateFlow(false)
    val isRepricing: StateFlow<Boolean> = _isRepricing.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(HistoryFilter.ALL)
    val activeFilter: StateFlow<HistoryFilter> = _activeFilter.asStateFlow()

    private val _navigateToDetail = MutableSharedFlow<Long>(extraBufferCapacity = 1)
    val navigateToDetail = _navigateToDetail.asSharedFlow()

    private var lastAnalyzedBitmap: Bitmap? = null

    init {
        viewModelScope.launch {
            locationHelper.savedLocationFlow.collect { saved ->
                if (saved != null) {
                    _currentLocation.value = saved
                }
            }
        }
    }

    fun observeScan(scanId: Long) = repository.observeById(scanId)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: HistoryFilter) {
        _activeFilter.value = filter
    }

    fun clearLocationMessage() {
        _locationMessage.value = null
    }

    fun showLocationMessage(message: String) {
        _locationMessage.value = message
    }

    fun detectGpsLocation() {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            _isDetectingLocation.value = true
            _locationMessage.value = null
            val detected = locationHelper.detectCurrentLocation()
            if (detected != null) {
                _currentLocation.value = detected
            } else {
                _locationMessage.value = "Lokasi GPS belum tersedia. Coba di luar ruangan atau pilih kota manual."
            }
            _isDetectingLocation.value = false
        }
    }

    fun selectLocation(info: LocationInfo) {
        _currentLocation.value = info
        _locationMessage.value = null
        viewModelScope.launch {
            locationHelper.saveLocation(info)
        }
    }

    fun saveManualLocation(placeText: String, currencyCode: String) {
        val cleaned = placeText.trim()
        if (cleaned.isEmpty()) return
        val parts = cleaned.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val city = parts.firstOrNull().orEmpty()
        val country = if (parts.size >= 2) parts.last() else "Indonesia"
        val info = LocationInfo(
            displayLabel = cleaned,
            city = city,
            region = "",
            country = country,
            currencyCode = currencyCode,
            isGpsDetected = false,
        )
        selectLocation(info)
    }

    fun analyzeCapturedBitmap(bitmap: Bitmap, rotationDegrees: Int = 0) {
        val prepared = try {
            repository.rotateAndScaleBitmap(bitmap, rotationDegrees)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare captured bitmap", e)
            _scanState.value = ScanUiState.Error("Gagal memproses foto kamera.")
            return
        }
        runAnalysis(prepared)
    }

    fun analyzeGalleryUri(uri: Uri) {
        viewModelScope.launch {
            _scanState.value = ScanUiState.Analyzing(null)
            val bitmap = repository.loadBitmapFromUri(uri)
            if (bitmap == null) {
                _scanState.value = ScanUiState.Error("Gagal membaca gambar. Silakan pilih foto lain.")
                return@launch
            }
            runAnalysis(bitmap)
        }
    }

    fun retryLastScan() {
        val cached = lastAnalyzedBitmap
        if (cached != null && !cached.isRecycled) {
            runAnalysis(cached)
        } else {
            _scanState.value = ScanUiState.Idle
        }
    }

    fun dismissScanError() {
        _scanState.value = ScanUiState.Idle
    }

    private fun runAnalysis(bitmap: Bitmap) {
        lastAnalyzedBitmap = bitmap
        val location = _currentLocation.value
        _scanState.value = ScanUiState.Analyzing(bitmap)

        viewModelScope.launch {
            try {
                val result = analyzer.analyzeObject(bitmap, location)
                val savedPath = repository.saveBitmapToInternal(bitmap)
                val entity = ScanEntity(
                    name = result.name,
                    category = result.category,
                    estimatedPrice = result.estimatedPrice,
                    marketPriceRange = result.marketPriceRange,
                    currency = result.currency,
                    priceNote = result.priceNote,
                    rarityLevel = result.rarityLevel,
                    rarityScore = result.rarityScore,
                    rarityReason = result.rarityReason,
                    dangerLevel = result.dangerLevel,
                    dangerScore = result.dangerScore,
                    dangerReason = result.dangerReason,
                    safetyTip = result.safetyTip,
                    functionSummary = result.functionSummary,
                    keyFactsJoined = result.keyFacts.joinToString(ScanEntity.FACT_DELIMITER),
                    confidencePercent = result.confidencePercent,
                    locationLabel = location.displayLabel,
                    imagePath = savedPath,
                )
                val insertedId = repository.insert(entity)
                _scanState.value = ScanUiState.Idle
                _navigateToDetail.tryEmit(insertedId)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _scanState.value = ScanUiState.Error(
                    message = "Waktu analisis habis. Periksa koneksi internet Anda lalu coba lagi.",
                    lastBitmap = bitmap,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Analisis AI gagal. Pastikan koneksi aktif lalu coba lagi.",
                    lastBitmap = bitmap,
                )
            }
        }
    }

    fun repriceScanForCurrentLocation(
        scan: ScanEntity,
        onError: (String) -> Unit,
    ) {
        if (_isRepricing.value) return
        val location = _currentLocation.value
        viewModelScope.launch {
            _isRepricing.value = true
            try {
                val bitmap = repository.loadBitmapFromPath(scan.imagePath)
                if (bitmap == null) {
                    onError("Foto asli tidak ditemukan untuk dianalisis ulang.")
                    return@launch
                }
                val result = analyzer.analyzeObject(bitmap, location)
                val updated = scan.copy(
                    name = result.name,
                    category = result.category,
                    estimatedPrice = result.estimatedPrice,
                    marketPriceRange = result.marketPriceRange,
                    currency = result.currency,
                    priceNote = result.priceNote,
                    rarityLevel = result.rarityLevel,
                    rarityScore = result.rarityScore,
                    rarityReason = result.rarityReason,
                    dangerLevel = result.dangerLevel,
                    dangerScore = result.dangerScore,
                    dangerReason = result.dangerReason,
                    safetyTip = result.safetyTip,
                    functionSummary = result.functionSummary,
                    keyFactsJoined = result.keyFacts.joinToString(ScanEntity.FACT_DELIMITER),
                    confidencePercent = result.confidencePercent,
                    locationLabel = location.displayLabel,
                )
                repository.update(updated)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Repricing timed out", e)
                onError("Waktu penyesuaian harga habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Repricing failed", e)
                onError(e.localizedMessage ?: "Gagal menyesuaikan harga untuk lokasi baru.")
            } finally {
                _isRepricing.value = false
            }
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    companion object {
        private const val TAG = "ScannerViewModel"
    }
}
