package com.yourco.commutecue.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

/**
 * Plain class with no DI-framework annotations — same pattern as GeofenceManager and
 * CueRepositoryImpl — so it works from either di/LocationModule.kt (Hilt) or
 * di/ServiceLocator.kt (manual).
 */
class CurrentLocationProvider(private val appContext: Context) {

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(appContext)
    }

    /**
     * Returns null — never throws — when permission is missing, location services are off,
     * or no fix arrives within the timeout. AddCueViewModel turns a null into a user-facing
     * message rather than a crash.
     */
    @SuppressLint("MissingPermission") // guarded by hasFineLocationPermission() below
    suspend fun getCurrentLocation(): Location? {
        if (!hasFineLocationPermission()) return null

        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setDurationMillis(FIX_TIMEOUT_MILLIS)
            .build()
        val cancellationTokenSource = CancellationTokenSource()

        return try {
            fusedLocationClient.getCurrentLocation(request, cancellationTokenSource.token).await()
        } catch (e: Exception) {
            null
        }
    }

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val FIX_TIMEOUT_MILLIS = 15_000L
    }
}
