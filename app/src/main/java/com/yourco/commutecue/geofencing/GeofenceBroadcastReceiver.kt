package com.yourco.commutecue.geofencing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.yourco.commutecue.domain.repository.CueRepository
import com.yourco.commutecue.notification.AlarmNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Two unrelated things arrive here, told apart by the Intent's action:
 *  1. A geofence transition, delivered by Play services via the PendingIntent that
 *     GeofenceManager registered (no action string of ours needed for the system to find
 *     this — GeofencingEvent.fromIntent() reads its own payload regardless of action).
 *  2. The "Dismiss" button tap on an alarm notification, which we built with a matching
 *     custom action (ACTION_DISMISS_ALARM) in AlarmNotifier.
 *
 * Hilt variant: @AndroidEntryPoint performs field injection because CommuteCueApp is
 * @HiltAndroidApp. If you're using the manual ServiceLocator instead, delete the
 * @AndroidEntryPoint/@Inject lines and replace their use below with:
 *     val cueRepository = (context.applicationContext as CommuteCueApp).serviceLocator.cueRepository
 */
@AndroidEntryPoint
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    @Inject
    lateinit var cueRepository: CueRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DISMISS_ALARM) {
            handleDismiss(context, intent)
            return
        }

        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent == null) {
            Log.w(TAG, "onReceive() got an intent with no geofencing payload; ignoring.")
            return
        }

        if (geofencingEvent.hasError()) {
            Log.e(TAG, "Geofencing error: ${describeErrorCode(geofencingEvent.errorCode)}")
            return
        }

        if (geofencingEvent.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) {
            // Only ENTER was ever requested — ignored defensively in case that changes.
            return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences
        if (triggeringGeofences.isNullOrEmpty()) {
            Log.w(TAG, "ENTER transition fired with no triggering geofences; ignoring.")
            return
        }

        handleEnterTransition(context, triggeringGeofences.mapNotNull { it.requestId.toLongOrNull() })
    }

    private fun handleDismiss(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(AlarmNotifier.EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    /**
     * onReceive() must return almost immediately, but looking up each reminder in Room is
     * real (if fast) I/O. goAsync() buys roughly 10 extra seconds before the OS can kill
     * the process — comfortably enough for this, without needing a foreground service just
     * to read a few rows.
     */
    private fun handleEnterTransition(context: Context, reminderIds: List<Long>) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                reminderIds.forEach { reminderId ->
                    val reminder = cueRepository.getReminder(reminderId)
                    if (reminder == null) {
                        Log.w(TAG, "No reminder with id $reminderId — it may have been deleted.")
                        return@forEach
                    }
                    if (!reminder.isActive) {
                        Log.i(TAG, "Reminder $reminderId fired but is marked inactive; skipping.")
                        return@forEach
                    }
                    AlarmNotifier.postAlarm(appContext, reminder)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed handling geofence ENTER transition", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun describeErrorCode(code: Int): String = when (code) {
        GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE ->
            "GEOFENCE_NOT_AVAILABLE — location services are likely off, or NLP is unavailable on this device."
        GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES ->
            "GEOFENCE_TOO_MANY_GEOFENCES — the device-wide 100-geofence limit was hit."
        GeofenceStatusCodes.GEOFENCE_TOO_MANY_PENDING_INTENTS ->
            "GEOFENCE_TOO_MANY_PENDING_INTENTS — too many distinct PendingIntents registered."
        else -> "Unknown geofencing error code $code"
    }

    companion object {
        private const val TAG = "GeofenceReceiver"

        /** Action on the PendingIntent GeofenceManager registers geofences with. */
        const val ACTION_GEOFENCE_TRANSITION = "com.yourco.commutecue.action.GEOFENCE_TRANSITION"

        /** Action on the PendingIntent behind an alarm notification's "Dismiss" button. */
        const val ACTION_DISMISS_ALARM = "com.yourco.commutecue.action.DISMISS_ALARM"
    }
}
