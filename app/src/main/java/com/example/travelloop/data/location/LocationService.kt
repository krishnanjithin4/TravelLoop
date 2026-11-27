package com.example.travelloop.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationService @Inject constructor(
    private val fusedLocationClient: FusedLocationProviderClient,
    @ApplicationContext private val context: Context
) {

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        return try {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                CancellationTokenSource().token
            ).await()
        } catch (e: Exception) {
            null
        }
    }

    fun getAddressFromLatLng(latLng: LatLng): String {
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (addresses?.isNotEmpty() == true) {
                addresses[0].getAddressLine(0) ?: "Unknown Address"
            } else {
                "Unknown Address"
            }
        } catch (e: Exception) {
            "Error fetching address"
        }
    }

    fun getReadableLocationName(latLng: LatLng): String {
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            if (addresses?.isNotEmpty() == true) {
                val addr = addresses[0]
                val locality = addr.locality ?: addr.subLocality ?: addr.subAdminArea ?: addr.adminArea
                val country = addr.countryName
                
                if (!locality.isNullOrBlank()) {
                    if (!country.isNullOrBlank() && !locality.contains(country, ignoreCase = true)) {
                        "$locality, $country"
                    } else {
                        locality
                    }
                } else {
                    val fullAddr = addr.getAddressLine(0) ?: ""
                    val parts = fullAddr.split(",").map { it.trim() }.filter { part ->
                        !part.matches(Regex(".*[A-Z0-9]{4}\\+[A-Z0-9]{2,}.*"))
                    }
                    if (parts.isNotEmpty()) parts.take(2).joinToString(", ") else "Oman"
                }
            } else {
                "Select Location"
            }
        } catch (e: Exception) {
            "Select Location"
        }
    }
}
