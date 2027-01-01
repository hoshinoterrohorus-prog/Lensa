package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

private val Context.locationDataStore by preferencesDataStore(name = "lensaharga_location")

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    private object Keys {
        val DISPLAY_LABEL = stringPreferencesKey("display_label")
        val CITY = stringPreferencesKey("city")
        val REGION = stringPreferencesKey("region")
        val COUNTRY = stringPreferencesKey("country")
        val CURRENCY = stringPreferencesKey("currency")
        val LAT = doublePreferencesKey("lat")
        val LNG = doublePreferencesKey("lng")
        val IS_GPS = booleanPreferencesKey("is_gps")
        val HAS_SAVED = booleanPreferencesKey("has_saved")
    }

    val savedLocationFlow: Flow<LocationInfo?> = context.locationDataStore.data.map { prefs ->
        if (prefs[Keys.HAS_SAVED] != true) return@map null
        val label = prefs[Keys.DISPLAY_LABEL] ?: return@map null
        LocationInfo(
            displayLabel = label,
            city = prefs[Keys.CITY].orEmpty(),
            region = prefs[Keys.REGION].orEmpty(),
            country = prefs[Keys.COUNTRY].orEmpty(),
            currencyCode = prefs[Keys.CURRENCY] ?: "IDR",
            latitude = prefs[Keys.LAT],
            longitude = prefs[Keys.LNG],
            isGpsDetected = prefs[Keys.IS_GPS] ?: false,
        )
    }

    suspend fun saveLocation(info: LocationInfo) {
        context.locationDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVED] = true
            prefs[Keys.DISPLAY_LABEL] = info.displayLabel
            prefs[Keys.CITY] = info.city
            prefs[Keys.REGION] = info.region
            prefs[Keys.COUNTRY] = info.country
            prefs[Keys.CURRENCY] = info.currencyCode
            if (info.latitude != null) prefs[Keys.LAT] = info.latitude else prefs.remove(Keys.LAT)
            if (info.longitude != null) prefs[Keys.LNG] = info.longitude else prefs.remove(Keys.LNG)
            prefs[Keys.IS_GPS] = info.isGpsDetected
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): LocationInfo? = withContext(Dispatchers.IO) {
        try {
            val location = getBestCurrentLocation() ?: return@withContext null
            val address = reverseGeocode(location.latitude, location.longitude)
            val city = address?.locality
                ?: address?.subAdminArea
                ?: address?.adminArea
                ?: ""
            val region = address?.adminArea.orEmpty()
            val country = address?.countryName ?: "Indonesia"
            val currency = guessCurrencyForCountry(address?.countryCode, country)
            val label = listOf(city, country)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(", ")
                .ifBlank { "%.2f, %.2f".format(location.latitude, location.longitude) }

            val info = LocationInfo(
                displayLabel = label,
                city = city,
                region = region,
                country = country,
                currencyCode = currency,
                latitude = location.latitude,
                longitude = location.longitude,
                isGpsDetected = true,
            )
            saveLocation(info)
            info
        } catch (e: Exception) {
            Log.e(TAG, "Failed to detect current location", e)
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getBestCurrentLocation(): Location? {
        val lastKnown = suspendCancellableCoroutine<Location?> { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
        if (lastKnown != null) return lastKnown

        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lng: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("id", "ID"))
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { addresses ->
                        cont.resume(addresses.firstOrNull())
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocoding failed", e)
            null
        }
    }

    companion object {
        private const val TAG = "LocationHelper"
    }
}
