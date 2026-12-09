package com.yourco.commutecue

import android.app.Application
import com.yourco.commutecue.notification.NotificationChannels
import dagger.hilt.android.HiltAndroidApp

/**
 * Hilt entry point. If you're using the manual ServiceLocator instead, drop the
 * @HiltAndroidApp annotation, add the `serviceLocator` property shown in the
 * ServiceLocator.kt doc comment, and keep the onCreate() body below either way —
 * the notification channel has to exist before anything can post to it.
 */
@HiltAndroidApp
class CommuteCueApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createChannels(this)
    }
}
