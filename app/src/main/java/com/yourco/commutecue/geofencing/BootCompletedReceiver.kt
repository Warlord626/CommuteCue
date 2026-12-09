package com.yourco.commutecue.geofencing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.yourco.commutecue.domain.repository.CueRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Geofences registered with GeofencingClient do NOT survive a device reboot — Play
 * services simply forgets them, with no error delivered when that happens. This also
 * listens for MY_PACKAGE_REPLACED since some OEM skins clear geofences on an app update too.
 *
 * Hilt variant: @AndroidEntryPoint performs field injection. If you're using the manual
 * ServiceLocator instead, delete the @AndroidEntryPoint/@Inject lines and replace their
 * use below with the ServiceLocator's cueRepository/geofenceManager properties, reached via
 * (context.applicationContext as CommuteCueApp).serviceLocator.
 */
@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject
    lateinit var cueRepository: CueRepository

    @Inject
    lateinit var geofenceManager: GeofenceManager

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val activeReminders = cueRepository.getActiveRemindersOnce()
                if (activeReminders.isEmpty()) {
                    Log.i(TAG, "No active reminders to re-register after boot.")
                    return@launch
                }

                when (val result = geofenceManager.registerGeofences(activeReminders)) {
                    GeofenceOperationResult.Success ->
                        Log.i(TAG, "Re-registered ${activeReminders.size} geofence(s) after boot.")

                    GeofenceOperationResult.MissingForegroundLocationPermission,
                    GeofenceOperationResult.MissingBackgroundLocationPermission ->
                        Log.w(TAG, "Couldn't re-register geofences after boot — permission missing: $result")

                    GeofenceOperationResult.LocationServicesDisabled ->
                        Log.w(TAG, "Couldn't re-register geofences after boot — location services are off.")

                    is GeofenceOperationResult.Failure ->
                        Log.e(TAG, "Couldn't re-register geofences after boot: ${result.message}", result.cause)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error re-registering geofences after boot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
