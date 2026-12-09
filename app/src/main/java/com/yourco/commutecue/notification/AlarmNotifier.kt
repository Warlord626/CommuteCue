package com.yourco.commutecue.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.yourco.commutecue.data.local.entity.CueReminder
import com.yourco.commutecue.geofencing.GeofenceBroadcastReceiver
import com.yourco.commutecue.ui.alarm.AlarmActivity

object AlarmNotifier {

    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    const val EXTRA_REMINDER_NOTE = "extra_reminder_note"

    fun postAlarm(context: Context, reminder: CueReminder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            // The user declined (or later revoked) notification permission. There's nothing
            // to post to — this is a dead end here, not an error: surface the missing
            // permission from the UI instead (e.g. a banner on the list screen), since this
            // code path has no visible surface of its own.
            return
        }

        // Reminder ids are a small, app-controlled sequence, so truncating Long -> Int for
        // use as both the notification id and PendingIntent request codes is safe in practice.
        val notificationId = reminder.id.toInt()

        val fullScreenPendingIntent = buildFullScreenPendingIntent(context, reminder, notificationId)
        val dismissPendingIntent = buildDismissPendingIntent(context, notificationId)

        val notification = NotificationCompat.Builder(context, NotificationChannels.ALARM_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // swap for CommuteCue's own icon
            .setContentTitle(reminder.title)
            .setContentText(reminder.note.ifBlank { "You're near this reminder." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.note))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Dismiss",
                dismissPendingIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun buildFullScreenPendingIntent(
        context: Context,
        reminder: CueReminder,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_HISTORY
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(EXTRA_REMINDER_NOTE, reminder.note)
        }
        return PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildDismissPendingIntent(context: Context, notificationId: Int): PendingIntent {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java).apply {
            action = GeofenceBroadcastReceiver.ACTION_DISMISS_ALARM
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
