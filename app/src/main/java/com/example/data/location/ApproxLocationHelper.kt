package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt

data class ApproximateZone(
    val approxLat: Double,
    val approxLng: Double,
)

object ApproxLocationHelper {

    private const val GRID_STEP_DEG = 0.05 // ~5.5 km zone grid; exact GPS is never stored

    fun roundToZone(lat: Double, lng: Double): ApproximateZone {
        val roundedLat = round(lat / GRID_STEP_DEG) * GRID_STEP_DEG
        val roundedLng = round(lng / GRID_STEP_DEG) * GRID_STEP_DEG
        return ApproximateZone(
            approxLat = roundedLat.coerceIn(-90.0, 90.0),
            approxLng = roundedLng.coerceIn(-180.0, 180.0),
        )
    }

    fun hasCoarseLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getApproximateZone(context: Context): ApproximateZone? {
        if (!hasCoarseLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        cont.resume(roundToZone(location.latitude, location.longitude))
                    } else {
                        cont.resume(null)
                    }
                }
                .addOnFailureListener {
                    cont.resume(null)
                }
        }
    }

    fun approxDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatApproxDistance(distanceKm: Double?): String {
        if (distanceKm == null) return "Zone hidden"
        return when {
            distanceKm < 5.0 -> "< 5 km"
            distanceKm < 15.0 -> "~${((distanceKm / 5).toInt() + 1) * 5} km"
            distanceKm < 100.0 -> "~${((distanceKm / 10).toInt()) * 10} km"
            else -> "${distanceKm.toInt()} km+"
        }
    }
}
