package com.yourco.commutecue.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.content.ContextCompat

object NotificationChannels {

    const val ALARM_CHANNEL_ID = "cue_alarm_channel"

    /**
     * Call once, as early as possible (CommuteCueApp.onCreate() is the right place).
     * Cheap and idempotent — creating a channel that already exists with identical
     * settings is a no-op.
     *
     * Important: a NotificationChannel's sound, vibration, and importance are frozen at
     * creation time. Calling createNotificationChannel() again with different settings but
     * the SAME id does NOT update it — Android silently ignores the change, since channel
     * settings are meant to be user-controlled from that point on. If you need to change
     * these later, ship a new channel id and migrate.
     */
    fun createChannels(context: Context) {
        val notificationManager =
            ContextCompat.getSystemService(context, NotificationManager::class.java) ?: return

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()

        val soundUri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val channel = NotificationChannel(
            ALARM_CHANNEL_ID,
            "Cue alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts you when you enter a saved reminder's radius."
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
            enableLights(true)
            setSound(soundUri, audioAttributes)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        notificationManager.createNotificationChannel(channel)
    }
}
