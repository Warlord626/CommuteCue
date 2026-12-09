package com.yourco.commutecue.geofencing

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.yourco.commutecue.data.local.entity.CueReminder
import kotlinx.coroutines.tasks.await

/** Typed outcome of a register/remove call — this is the "clear error handling" surface. */
sealed interface GeofenceOperationResult {
    data object Success : GeofenceOperationResult
    data object MissingForegroundLocationPermission : GeofenceOperationResult
    data object MissingBackgroundLocationPermission : GeofenceOperationResult
    data object LocationServicesDisabled : GeofenceOperationResult
    data class Failure(val message: String, val cause: Throwable? = null) : GeofenceOperationResult
}

/**
 * Plain class with no DI-framework annotations (same pattern as CueRepositoryImpl) so it
 * works from either di/GeofencingModule.kt (Hilt) or di/ServiceLocator.kt (manual).
 *
 * Construct with an application Context, not an Activity Context — this instance is
 * expected to live as long as the app process, held by whichever DI setup you picked.
 */
class GeofenceManager(
    private val appContext: Context,
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(appContext)
) {

    /**
     * One shared PendingIntent for every registered geofence. GeofencingClient delivers
     * all transitions through whatever PendingIntent you registered them with, so a single
     * one targeting GeofenceBroadcastReceiver is all that's needed — the receiver tells
     * reminders apart via each Geofence's requestId.
     *
     * FLAG_MUTABLE is required here, not optional: Play services writes the GeofencingEvent
     * extras into this Intent when it fires. An immutable PendingIntent silently drops the
     * callback — there's no exception, the transition just never arrives.
     */
    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(appContext, GeofenceBroadcastReceiver::class.java).apply {
            action = GeofenceBroadcastReceiver.ACTION_GEOFENCE_TRANSITION
        }
        PendingIntent.getBroadcast(
            appContext,
            GEOFENCE_PENDING_INTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @SuppressLint("MissingPermission") // verified by checkPermissionAndLocationIssue() below
    suspend fun registerGeofences(reminders: List<CueReminder>): GeofenceOperationResult {
        if (reminders.isEmpty()) return GeofenceOperationResult.Success

        checkPermissionAndLocationIssue()?.let { return it }

        val geofences = reminders.map { it.toGeofence() }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        return try {
            geofencingClient.addGeofences(request, geofencePendingIntent).await()
            GeofenceOperationResult.Success
        } catch (e: ApiException) {
            GeofenceOperationResult.Failure(describeApiException(e), e)
        } catch (e: SecurityException) {
            // Guards a race between the permission check above and this call (e.g. the
            // user revoked location permission from Settings in between).
            GeofenceOperationResult.MissingForegroundLocationPermission
        }
    }

    suspend fun registerGeofence(reminder: CueReminder): GeofenceOperationResult =
        registerGeofences(listOf(reminder))

    suspend fun removeGeofences(reminderIds: List<Long>): GeofenceOperationResult {
        if (reminderIds.isEmpty()) return GeofenceOperationResult.Success
        return try {
            geofencingClient.removeGeofences(reminderIds.map { it.toString() }).await()
            GeofenceOperationResult.Success
        } catch (e: ApiException) {
            GeofenceOperationResult.Failure(describeApiException(e), e)
        }
    }

    suspend fun removeGeofence(reminderId: Long): GeofenceOperationResult =
        removeGeofences(listOf(reminderId))

    /** Clears every geofence this app has registered, regardless of which reminder it belongs to. */
    suspend fun removeAllGeofences(): GeofenceOperationResult = try {
        geofencingClient.removeGeofences(geofencePendingIntent).await()
        GeofenceOperationResult.Success
    } catch (e: ApiException) {
        GeofenceOperationResult.Failure(describeApiException(e), e)
    }

    /** Returns null when everything's fine; a specific result describing the problem otherwise. */
    private fun checkPermissionAndLocationIssue(): GeofenceOperationResult? {
        val fineGranted = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted) return GeofenceOperationResult.MissingForegroundLocationPermission

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val backgroundGranted = ContextCompat.checkSelfPermission(
                appContext, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!backgroundGranted) return GeofenceOperationResult.MissingBackgroundLocationPermission
        }

        if (!isLocationEnabled()) return GeofenceOperationResult.LocationServicesDisabled

        return null
    }

    private fun isLocationEnabled(): Boolean {
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(locationManager)
    }

    private fun describeApiException(e: ApiException): String = when (e.statusCode) {
        GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
            "Geofencing isn't available right now — location services may be off, or the " +
                "device is in a restricted power-saving mode."
        GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
            "Too many geofences are registered (the device-wide limit is 100, shared across all apps)."
        GeofenceStatusCodes.GEOFENCE_TOO_MANY_PENDING_INTENTS ->
            "Too many distinct PendingIntents are registered for geofencing."
        else -> "Geofencing API error (status=${e.statusCode}): ${e.message}"
    }

    private fun CueReminder.toGeofence(): Geofence =
        Geofence.Builder()
            .setRequestId(id.toString())
            .setCircularRegion(latitude, longitude, radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .build()

    companion object {
        private const val GEOFENCE_PENDING_INTENT_REQUEST_CODE = 100
    }
}
